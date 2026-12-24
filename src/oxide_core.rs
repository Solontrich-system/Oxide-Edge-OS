//! Oxide-Core security authority.
//!
//! This module provides a deny-by-default authorization policy and bounded audit log.
//! Policy construction belongs to trusted application startup code.
//! Every subsystem must call authorize before performing a protected operation.
//!
//! This is an in-process policy layer, not an operating-system sandbox.

use std::{
    collections::{BTreeSet, VecDeque},
    sync::Mutex,
    time::{SystemTime, UNIX_EPOCH},
};

const DEFAULT_AUDIT_CAPACITY: usize = 1_024;
const MAX_IDENTIFIER_LENGTH: usize = 128;

#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Hash)]
pub enum Operation {
    FileRead,
    FileWrite,
    FileDelete,
    AppInstall,
    AppLaunch,
    AppStop,
    AppManage,
    WasmExecute,
    WindowManage,
    SettingsRead,
    SettingsWrite,
    NotificationSend,
    SystemInfoRead,
    PublisherTrustManage,
}

#[derive(Debug, Clone, PartialEq, Eq, PartialOrd, Ord, Hash)]
pub struct PrincipalId(String);

impl PrincipalId {
    pub fn new(value: impl Into<String>) -> Result<Self, CoreError> {
        let value = value.into();
        validate_identifier(&value)?;
        Ok(Self(value))
    }

    pub fn as_str(&self) -> &str {
        &self.0
    }
}

#[derive(Debug, Clone, PartialEq, Eq, PartialOrd, Ord, Hash)]
pub struct ResourceId(String);

impl ResourceId {
    pub fn new(value: impl Into<String>) -> Result<Self, CoreError> {
        let value = value.into();
        validate_identifier(&value)?;
        Ok(Self(value))
    }

    pub fn as_str(&self) -> &str {
        &self.0
    }
}

fn validate_identifier(value: &str) -> Result<(), CoreError> {
    if value.is_empty() || value.len() > MAX_IDENTIFIER_LENGTH {
        return Err(CoreError::InvalidIdentifier);
    }

    if !value.bytes().all(|byte| {
        byte.is_ascii_alphanumeric()
            || matches!(byte, b'.' | b'_' | b'-' | b':' | b'/')
    }) {
        return Err(CoreError::InvalidIdentifier);
    }

    if value.split('/').any(|part| part == "." || part == "..") {
        return Err(CoreError::InvalidIdentifier);
    }

    Ok(())
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct AccessRequest {
    pub principal: PrincipalId,
    pub operation: Operation,
    pub resource: ResourceId,
}

impl AccessRequest {
    pub fn new(
        principal: impl Into<String>,
        operation: Operation,
        resource: impl Into<String>,
    ) -> Result<Self, CoreError> {
        Ok(Self {
            principal: PrincipalId::new(principal)?,
            operation,
            resource: ResourceId::new(resource)?,
        })
    }
}

#[derive(Debug, Clone, PartialEq, Eq, PartialOrd, Ord)]
struct Grant {
    principal: PrincipalId,
    operation: Operation,
    resource: ResourceId,
}

/// Immutable after construction. Use exact resource identifiers only.
#[derive(Debug, Clone, Default)]
pub struct SecurityPolicy {
    grants: BTreeSet<Grant>,
}

impl SecurityPolicy {
    /// Add a grant during trusted startup policy construction.
    pub fn allow(
        mut self,
        principal: impl Into<String>,
        operation: Operation,
        resource: impl Into<String>,
    ) -> Result<Self, CoreError> {
        self.grants.insert(Grant {
            principal: PrincipalId::new(principal)?,
            operation,
            resource: ResourceId::new(resource)?,
        });
        Ok(self)
    }

    fn permits(&self, request: &AccessRequest) -> bool {
        self.grants.contains(&Grant {
            principal: request.principal.clone(),
            operation: request.operation,
            resource: request.resource.clone(),
        })
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum DecisionReason {
    ExplicitGrant,
    NoMatchingGrant,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Decision {
    pub allowed: bool,
    pub reason: DecisionReason,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct AuditEvent {
    pub timestamp_unix_seconds: u64,
    pub request: AccessRequest,
    pub decision: Decision,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum CoreError {
    InvalidIdentifier,
    AuditUnavailable,
}

impl std::fmt::Display for CoreError {
    fn fmt(&self, formatter: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        match self {
            Self::InvalidIdentifier => formatter.write_str("invalid security identifier"),
            Self::AuditUnavailable => formatter.write_str("security audit log unavailable"),
        }
    }
}

impl std::error::Error for CoreError {}

/// Central authorization point shared by protected Oxide Edge subsystems.
pub struct OxideCore {
    policy: SecurityPolicy,
    audit_capacity: usize,
    audit_log: Mutex<VecDeque<AuditEvent>>,
}

impl OxideCore {
    pub fn new(policy: SecurityPolicy) -> Self {
        Self::with_audit_capacity(policy, DEFAULT_AUDIT_CAPACITY)
    }

    pub fn with_audit_capacity(policy: SecurityPolicy, capacity: usize) -> Self {
        Self {
            policy,
            audit_capacity: capacity.max(1),
            audit_log: Mutex::new(VecDeque::with_capacity(capacity.max(1))),
        }
    }

    /// Authorize one request. Missing grants always result in denial.
    /// If the audit log is unavailable, this method fails closed.
    pub fn authorize(&self, request: AccessRequest) -> Result<Decision, CoreError> {
        let allowed = self.policy.permits(&request);
        let decision = Decision {
            allowed,
            reason: if allowed {
                DecisionReason::ExplicitGrant
            } else {
                DecisionReason::NoMatchingGrant
            },
        };

        let timestamp = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .unwrap_or_default()
            .as_secs();

        let mut audit = self.audit_log.lock().map_err(|_| CoreError::AuditUnavailable)?;
        if audit.len() == self.audit_capacity {
            audit.pop_front();
        }
        audit.push_back(AuditEvent {
            timestamp_unix_seconds: timestamp,
            request,
            decision: decision.clone(),
        });

        Ok(decision)
    }

    /// Return a snapshot of the retained security events.
    pub fn audit_events(&self) -> Result<Vec<AuditEvent>, CoreError> {
        let audit = self.audit_log.lock().map_err(|_| CoreError::AuditUnavailable)?;
        Ok(audit.iter().cloned().collect())
    }

    pub fn audit_capacity(&self) -> usize {
        self.audit_capacity
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn denies_everything_without_an_explicit_grant() {
        let core = OxideCore::new(SecurityPolicy::default());
        let request = AccessRequest::new("app.notes", Operation::FileRead, "documents/note.txt")
            .unwrap();

        let decision = core.authorize(request).unwrap();

        assert!(!decision.allowed);
        assert_eq!(decision.reason, DecisionReason::NoMatchingGrant);
    }

    #[test]
    fn permits_only_an_exact_grant() {
        let policy = SecurityPolicy::default()
            .allow("app.notes", Operation::FileRead, "documents/note.txt")
            .unwrap();
        let core = OxideCore::new(policy);

        let allowed = AccessRequest::new(
            "app.notes",
            Operation::FileRead,
            "documents/note.txt",
        )
        .unwrap();
        let different_resource = AccessRequest::new(
            "app.notes",
            Operation::FileRead,
            "documents/private.txt",
        )
        .unwrap();
        let different_operation = AccessRequest::new(
            "app.notes",
            Operation::FileWrite,
            "documents/note.txt",
        )
        .unwrap();

        assert!(core.authorize(allowed).unwrap().allowed);
        assert!(!core.authorize(different_resource).unwrap().allowed);
        assert!(!core.authorize(different_operation).unwrap().allowed);
    }

    #[test]
    fn rejects_empty_oversized_and_traversal_identifiers() {
        assert_eq!(PrincipalId::new("").unwrap_err(), CoreError::InvalidIdentifier);
        assert_eq!(ResourceId::new("../secret").unwrap_err(), CoreError::InvalidIdentifier);
        assert_eq!(
            ResourceId::new("a".repeat(MAX_IDENTIFIER_LENGTH + 1)).unwrap_err(),
            CoreError::InvalidIdentifier
        );
    }

    #[test]
    fn records_allowed_and_denied_requests() {
        let core = OxideCore::new(SecurityPolicy::default());
        let request = AccessRequest::new("app.reader", Operation::FileRead, "docs/readme.txt")
            .unwrap();

        let _ = core.authorize(request).unwrap();

        let events = core.audit_events().unwrap();
        assert_eq!(events.len(), 1);
        assert!(!events[0].decision.allowed);
        assert_eq!(events[0].request.principal.as_str(), "app.reader");
    }

    #[test]
    fn audit_log_discards_oldest_events_at_capacity() {
        let core = OxideCore::with_audit_capacity(SecurityPolicy::default(), 2);

        for resource in ["docs/one", "docs/two", "docs/three"] {
            let request = AccessRequest::new("app.reader", Operation::FileRead, resource)
                .unwrap();
            core.authorize(request).unwrap();
        }

        let events = core.audit_events().unwrap();
        assert_eq!(events.len(), 2);
        assert_eq!(events[0].request.resource.as_str(), "docs/two");
        assert_eq!(events[1].request.resource.as_str(), "docs/three");
    }

    #[test]
    fn zero_audit_capacity_is_clamped_to_one() {
        let core = OxideCore::with_audit_capacity(SecurityPolicy::default(), 0);
        assert_eq!(core.audit_capacity(), 1);
    }
}
