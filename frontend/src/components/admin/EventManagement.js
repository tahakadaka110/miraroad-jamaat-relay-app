import React, { useState, useEffect } from 'react';

const EventManagement = ({ apiUrl, getAuthHeaders }) => {
  const [events, setEvents] = useState([]);
  const [allGroups, setAllGroups] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [message, setMessage] = useState({ text: '', success: null });
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [editingEvent, setEditingEvent] = useState(null);
  const [eventForm, setEventForm] = useState({
    title: '',
    videoId: '',
    description: '',
    status: 'inactive',
    allowedGroups: [],
    logoBase64: ''
  });
  const [logoPreview, setLogoPreview] = useState('');

  useEffect(() => {
    fetchEvents();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    // Fetch groups when showing create or edit form
    if ((showCreateForm || editingEvent) && allGroups.length === 0) {
      fetchGroups();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [showCreateForm, editingEvent]);

  useEffect(() => {
    // Auto-dismiss message after 3 seconds
    if (message.text) {
      const timer = setTimeout(() => {
        setMessage({ text: '', success: null });
      }, 3000);
      return () => clearTimeout(timer);
    }
  }, [message]);

  const fetchGroups = async () => {
    try {
      const res = await fetch(`${apiUrl}/admin/groups`, {
        headers: getAuthHeaders(),
      });
      const data = await res.json();
      if (data.success) {
        setAllGroups(data.groups || []);
      }
    } catch (error) {
      console.error('Error fetching groups:', error);
    }
  };

  const fetchEvents = async () => {
    try {
      setLoading(true);
      setError(null);
      const res = await fetch(`${apiUrl}/admin/events`, {
        headers: getAuthHeaders(),
      });

      if (!res.ok) {
        throw new Error(`Server error: ${res.status}`);
      }

      const data = await res.json();
      if (data.success) {
        setEvents(data.events || []);
        setError(null);
      } else {
        setError(data.message || 'Failed to fetch events');
      }
    } catch (error) {
      console.error('Error fetching events:', error);
      setError('Unable to load events. Please check your connection and try again.');
    } finally {
      setLoading(false);
    }
  };

  const handleLogoChange = (e) => {
    const file = e.target.files[0];
    if (file) {
      // Check file size (max 2MB)
      if (file.size > 2 * 1024 * 1024) {
        setMessage({ text: 'Logo file size must be less than 2MB', success: false });
        return;
      }

      // Check file type
      if (!file.type.startsWith('image/')) {
        setMessage({ text: 'Please select an image file', success: false });
        return;
      }

      const reader = new FileReader();
      reader.onloadend = () => {
        const base64String = reader.result;
        setEventForm({ ...eventForm, logoBase64: base64String });
        setLogoPreview(base64String);
        setMessage({ text: '', success: null });
      };
      reader.readAsDataURL(file);
    }
  };

  const handleCreateEvent = async (e) => {
    e.preventDefault();
    setLoading(true);
    setMessage({ text: '', success: null });

    try {
      const eventData = {
        ...eventForm
      };

      const res = await fetch(`${apiUrl}/admin/events`, {
        method: 'POST',
        headers: getAuthHeaders(),
        body: JSON.stringify(eventData)
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'Event created successfully', success: true });
        setShowCreateForm(false);
        setEventForm({
          title: '', videoId: '', description: '', status: 'inactive',
          allowedGroups: [], logoBase64: ''
        });
        setLogoPreview('');
        fetchEvents();
      } else {
        setMessage({ text: data.message || 'Failed to create event', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error creating event', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleUpdateEvent = async (e) => {
    e.preventDefault();
    setLoading(true);
    setMessage({ text: '', success: null });

    try {
      const eventData = {
        ...eventForm
      };

      const res = await fetch(`${apiUrl}/admin/events/${editingEvent.eventId}`, {
        method: 'PUT',
        headers: getAuthHeaders(),
        body: JSON.stringify(eventData)
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'Event updated successfully', success: true });
        setEditingEvent(null);
        setEventForm({
          title: '', videoId: '', description: '', status: 'inactive',
          allowedGroups: [], logoBase64: ''
        });
        setLogoPreview('');
        fetchEvents();
      } else {
        setMessage({ text: data.message || 'Failed to update event', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error updating event', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleDeleteEvent = async (eventId) => {
    if (!window.confirm('Delete this event?')) return;

    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/events/${eventId}`, {
        method: 'DELETE',
        headers: getAuthHeaders(),
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'Event deleted successfully', success: true });
        fetchEvents();
      } else {
        setMessage({ text: data.message || 'Failed to delete event', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error deleting event', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleActivateEvent = async (eventId) => {
    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/events/${eventId}/activate`, {
        method: 'PUT',
        headers: getAuthHeaders(),
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'Event activated successfully', success: true });
        fetchEvents();
      } else {
        setMessage({ text: data.message || 'Failed to activate event', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error activating event', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleDeactivateEvent = async (eventId) => {
    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/events/${eventId}/deactivate`, {
        method: 'PUT',
        headers: getAuthHeaders(),
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'Event deactivated successfully', success: true });
        fetchEvents();
      } else {
        setMessage({ text: data.message || 'Failed to deactivate event', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error deactivating event', success: false });
    } finally {
      setLoading(false);
    }
  };

  const startEdit = (event) => {
    setEditingEvent(event);
    setEventForm({
      title: event.title,
      videoId: event.videoId,
      description: event.description || '',
      status: event.status,
      allowedGroups: event.allowedGroups || [],
      logoBase64: event.logoBase64 || ''
    });
    setLogoPreview(event.logoBase64 || '');
    setShowCreateForm(false);
  };

  if (loading && events.length === 0) {
    return <div className="admin-loading">Loading events...</div>;
  }

  return (
    <div className="event-management">
      <h2>Manage Events</h2>

      {message.text && (
        <div className={`admin-message ${message.success ? 'admin-message-success' : 'admin-message-error'}`}>
          {message.text}
        </div>
      )}

      {!showCreateForm && !editingEvent && (
        <>
          {error && !events.length ? (
            <div className="admin-message admin-message-error" style={{ marginTop: '1.5rem' }}>
              <p>{error}</p>
              <button
                className="admin-btn admin-btn-secondary"
                onClick={fetchEvents}
                style={{ marginTop: '1rem' }}
              >
                Retry
              </button>
            </div>
          ) : (
            <>
              <div className="admin-action-bar">
                <button className="admin-btn admin-btn-primary" onClick={() => setShowCreateForm(true)}>
                  Create Event
                </button>
              </div>

              <div style={{ overflowX: 'auto' }}>
                <table className="admin-table">
                <thead>
                  <tr>
                    <th>Title</th>
                    <th>Video ID</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {events.length === 0 ? (
                    <tr>
                      <td colSpan="4" style={{ textAlign: 'center', padding: '2rem', color: '#666' }}>
                        No events found
                      </td>
                    </tr>
                  ) : (
                    events.map((event) => (
                    <tr key={event.eventId}>
                      <td>{event.title}</td>
                      <td>{event.videoId}</td>
                      <td>
                        <span className={`status-badge ${event.status === 'active' ? 'status-badge-active' : 'status-badge-inactive'}`}>
                          {event.status}
                        </span>
                      </td>
                      <td>
                        <div className="table-actions-cell">
                          <button className="table-action-btn table-action-btn-primary" onClick={() => startEdit(event)}>Edit</button>
                          <button className="table-action-btn table-action-btn-danger" onClick={() => handleDeleteEvent(event.eventId)}>Delete</button>
                          {event.status === 'inactive' && (
                            <button className="table-action-btn table-action-btn-enable" onClick={() => handleActivateEvent(event.eventId)}>Activate</button>
                          )}
                          {event.status === 'active' && (
                            <button className="table-action-btn table-action-btn-disable" onClick={() => handleDeactivateEvent(event.eventId)}>Deactivate</button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
            </>
          )}
        </>
      )}

      {(showCreateForm || editingEvent) && (
        <form onSubmit={editingEvent ? handleUpdateEvent : handleCreateEvent} className="admin-form">
          <h3>{editingEvent ? 'Edit Event' : 'Create Event'}</h3>
          <div className="admin-form-group">
            <label className="admin-form-label">Event Title *</label>
            <input
              type="text"
              className="admin-form-input"
              placeholder="Event Title"
              value={eventForm.title}
              onChange={(e) => setEventForm({ ...eventForm, title: e.target.value })}
              required
            />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Video ID *</label>
            <input
              type="text"
              className="admin-form-input"
              placeholder="Video ID"
              value={eventForm.videoId}
              onChange={(e) => setEventForm({ ...eventForm, videoId: e.target.value })}
              required
            />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Description</label>
            <textarea
              className="admin-form-input"
              placeholder="Description"
              value={eventForm.description}
              onChange={(e) => setEventForm({ ...eventForm, description: e.target.value })}
              rows={3}
            />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Status *</label>
            <select
              className="admin-form-input"
              value={eventForm.status}
              onChange={(e) => setEventForm({ ...eventForm, status: e.target.value })}
              required
            >
              <option value="inactive">Inactive</option>
              <option value="active">Active</option>
            </select>
            <p className="admin-form-hint">Note: Only one event can be active at a time. Activating this event will deactivate all others.</p>
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Event Logo</label>
            <input
              type="file"
              className="admin-form-input"
              accept="image/*"
              onChange={handleLogoChange}
            />
            <p className="admin-form-hint">Max file size: 2MB. This logo will be displayed in the user dashboard header during the event.</p>
          </div>
          {logoPreview && (
            <div className="admin-form-group">
              <label className="admin-form-label">Logo Preview</label>
              <img
                src={logoPreview}
                alt="Event Logo Preview"
                style={{
                  width: '100px',
                  height: '100px',
                  objectFit: 'contain',
                  border: '2px solid var(--shadow-primary, rgba(128, 0, 32, 0.2))',
                  borderRadius: '8px',
                  padding: '10px',
                  background: '#fff'
                }}
              />
            </div>
          )}
          {allGroups && allGroups.length > 0 && (
            <div className="admin-form-group">
              <label className="admin-form-label">Groups</label>
              <div className="group-checkbox-container">
                {allGroups.map(group => (
                  <label key={group.groupId} className="admin-form-checkbox">
                    <input
                      type="checkbox"
                      checked={eventForm.allowedGroups.includes(group.groupId)}
                      onChange={(e) => {
                        if (e.target.checked) {
                          setEventForm({
                            ...eventForm,
                            allowedGroups: [...eventForm.allowedGroups, group.groupId]
                          });
                        } else {
                          setEventForm({
                            ...eventForm,
                            allowedGroups: eventForm.allowedGroups.filter(id => id !== group.groupId)
                          });
                        }
                      }}
                    />
                    <span>{group.name}</span>
                  </label>
                ))}
              </div>
            </div>
          )}
          <div className="admin-btn-group">
            <button type="submit" className="admin-btn admin-btn-primary" disabled={loading}>{editingEvent ? 'Update' : 'Create'}</button>
            <button type="button" className="admin-btn admin-btn-secondary" onClick={() => {
              setShowCreateForm(false);
              setEditingEvent(null);
            }}>Cancel</button>
          </div>
        </form>
      )}
    </div>
  );
};

export default EventManagement;
