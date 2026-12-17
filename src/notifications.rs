//! In-process notification center with unread tracking and dismissal.
use std::{collections::VecDeque, io, time::{SystemTime, UNIX_EPOCH}};

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum NotificationLevel { Info, Success, Warning, Error }

impl NotificationLevel {
    pub fn as_str(self) -> &'static str {
        match self {
            Self::Info => "info",
            Self::Success => "success",
            Self::Warning => "warning",
            Self::Error => "error",
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Notification {
    pub id: u64,
    pub title: String,
    pub message: String,
    pub level: NotificationLevel,
    pub created_at: u64,
    pub read: bool,
}

#[derive(Debug, Clone)]
pub struct NotificationCenter {
    items: VecDeque<Notification>,
    next_id: u64,
    capacity: usize,
}

impl Default for NotificationCenter {
    fn default() -> Self { Self { items: VecDeque::new(), next_id: 1, capacity: 100 } }
}

impl NotificationCenter {
    pub fn new() -> Self { Self::default() }

    pub fn with_capacity(capacity: usize) -> Self {
        Self { capacity: capacity.max(1), ..Self::default() }
    }

    pub fn push(&mut self, title: impl Into<String>, message: impl Into<String>, level: NotificationLevel) -> io::Result<u64> {
        let title = title.into();
        if title.trim().is_empty() {
            return Err(io::Error::new(io::ErrorKind::InvalidInput, "notification title cannot be empty"));
        }
        let id = self.next_id;
        self.next_id = self.next_id.checked_add(1)
            .ok_or_else(|| io::Error::new(io::ErrorKind::Other, "notification identifier space exhausted"))?;
        let created_at = SystemTime::now().duration_since(UNIX_EPOCH).unwrap_or_default().as_secs();
        self.items.push_back(Notification { id, title, message: message.into(), level, created_at, read: false });
        while self.items.len() > self.capacity { self.items.pop_front(); }
        Ok(id)
    }

    pub fn list(&self) -> impl DoubleEndedIterator<Item = &Notification> { self.items.iter() }

    pub fn unread_count(&self) -> usize { self.items.iter().filter(|item| !item.read).count() }

    pub fn mark_read(&mut self, id: u64) -> io::Result<()> {
        let item = self.items.iter_mut().find(|item| item.id == id)
            .ok_or_else(|| io::Error::new(io::ErrorKind::NotFound, "notification not found"))?;
        item.read = true;
        Ok(())
    }

    pub fn mark_all_read(&mut self) {
        for item in &mut self.items { item.read = true; }
    }

    pub fn dismiss(&mut self, id: u64) -> io::Result<Notification> {
        let index = self.items.iter().position(|item| item.id == id)
            .ok_or_else(|| io::Error::new(io::ErrorKind::NotFound, "notification not found"))?;
        self.items.remove(index).ok_or_else(|| io::Error::new(io::ErrorKind::NotFound, "notification not found"))
    }

    pub fn clear(&mut self) { self.items.clear(); }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn counts_reads_and_dismisses_notifications() {
        let mut center = NotificationCenter::with_capacity(2);
        let first = center.push("Build", "Build completed", NotificationLevel::Success).unwrap();
        center.push("Storage", "Low space", NotificationLevel::Warning).unwrap();
        assert_eq!(center.unread_count(), 2);
        center.mark_read(first).unwrap();
        assert_eq!(center.unread_count(), 1);
        center.dismiss(first).unwrap();
        assert_eq!(center.list().count(), 1);
    }

    #[test]
    fn enforces_capacity() {
        let mut center = NotificationCenter::with_capacity(1);
        center.push("One", "", NotificationLevel::Info).unwrap();
        center.push("Two", "", NotificationLevel::Info).unwrap();
        assert_eq!(center.list().count(), 1);
    }
}
