import React, { useState, useEffect } from 'react';

const ReportManagement = ({ apiUrl, getAuthHeaders }) => {
  const [events, setEvents] = useState([]);
  const [selectedEvent, setSelectedEvent] = useState('');
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState({ text: '', type: '' });

  // Fetch events on component mount
  useEffect(() => {
    fetchEvents();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const fetchEvents = async () => {
    try {
      const res = await fetch(`${apiUrl}/admin/events`, {
        method: 'GET',
        headers: getAuthHeaders(),
      });

      if (res.ok) {
        const data = await res.json();
        if (data.success && data.events) {
          setEvents(data.events);
          if (data.events.length > 0) {
            setSelectedEvent(data.events[0].eventId);
          }
        }
      }
    } catch (error) {
      console.error('Error fetching events:', error);
    }
  };

  const downloadReport = async (reportType, eventId = null) => {
    setLoading(true);
    setMessage({ text: '', type: '' });

    try {
      let url = `${apiUrl}/admin/reports/${reportType}`;
      if (eventId) {
        url = `${apiUrl}/admin/reports/event-login/${eventId}`;
      }

      const res = await fetch(url, {
        method: 'GET',
        headers: getAuthHeaders(),
      });

      if (!res.ok) {
        const errorData = await res.json();
        setMessage({
          text: errorData.message || 'Failed to download report',
          type: 'error'
        });
        setLoading(false);
        return;
      }

      // Get filename from Content-Disposition header
      const contentDisposition = res.headers.get('Content-Disposition');
      let filename = 'report.xlsx';
      if (contentDisposition) {
        const filenameMatch = contentDisposition.match(/filename="?(.+)"?/);
        if (filenameMatch) {
          filename = filenameMatch[1];
        }
      }

      // Download the file
      const blob = await res.blob();
      const downloadUrl = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = downloadUrl;
      link.download = filename;
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      window.URL.revokeObjectURL(downloadUrl);

      setMessage({
        text: 'Report downloaded successfully!',
        type: 'success'
      });
    } catch (error) {
      console.error('Error downloading report:', error);
      setMessage({
        text: 'Error downloading report. Please try again.',
        type: 'error'
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="report-management">
      <h2>Download Reports</h2>
      <p style={{
        color: '#666',
        marginBottom: '2rem',
        fontSize: '0.95rem',
        lineHeight: '1.6'
      }}>
        Download user and event data reports in Excel format. All reports include detailed information and are ready for analysis.
      </p>

      {message.text && (
        <div className={`admin-message admin-message-${message.type}`}>
          {message.text}
        </div>
      )}

      {/* User Reports Section */}
      <div className="admin-action-card">
        <h3 style={{
          color: 'var(--primary-color, #800020)',
          fontSize: '1.15rem',
          fontWeight: 600,
          marginBottom: '1.5rem',
          paddingBottom: '0.75rem',
          borderBottom: '2px solid rgba(33, 150, 243, 0.2)'
        }}>
          User Reports
        </h3>

        <div style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(250px, 1fr))',
          gap: '1rem',
          marginBottom: '1rem'
        }}>
          <button
            className="table-action-btn table-action-btn-primary"
            onClick={() => downloadReport('total-users')}
            disabled={loading}
            style={{
              width: '100%',
              padding: '1rem',
              fontSize: '0.95rem',
              borderRadius: '8px'
            }}
          >
            Total Users Report
          </button>

          <button
            className="table-action-btn table-action-btn-primary"
            onClick={() => downloadReport('enabled-users')}
            disabled={loading}
            style={{
              width: '100%',
              padding: '1rem',
              fontSize: '0.95rem',
              borderRadius: '8px'
            }}
          >
            Enabled Users Report
          </button>

          <button
            className="table-action-btn table-action-btn-secondary"
            onClick={() => downloadReport('disabled-users')}
            disabled={loading}
            style={{
              width: '100%',
              padding: '1rem',
              fontSize: '0.95rem',
              borderRadius: '8px'
            }}
          >
            Disabled Users Report
          </button>

          <button
            className="table-action-btn table-action-btn-primary"
            onClick={() => downloadReport('active-users')}
            disabled={loading}
            style={{
              width: '100%',
              padding: '1rem',
              fontSize: '0.95rem',
              borderRadius: '8px'
            }}
          >
            Active Users Report
          </button>
        </div>

        <p style={{
          color: '#999',
          fontSize: '0.85rem',
          marginTop: '1rem',
          fontStyle: 'italic'
        }}>
          User reports include ITS Number, Name, Mobile Number, Status, Groups, and Login History
        </p>
      </div>

      {/* Event-Based Login Report Section */}
      <div className="admin-action-card" style={{ marginTop: '2rem' }}>
        <h3 style={{
          color: 'var(--primary-color, #800020)',
          fontSize: '1.15rem',
          fontWeight: 600,
          marginBottom: '1.5rem',
          paddingBottom: '0.75rem',
          borderBottom: '2px solid rgba(33, 150, 243, 0.2)'
        }}>
          Event-Based Login Report
        </h3>

        <p style={{
          color: '#666',
          marginBottom: '1.5rem',
          fontSize: '0.9rem',
          lineHeight: '1.5'
        }}>
          Download login details for a specific event including user information and login timestamps.
        </p>

        <div className="admin-form-group">
          <label className="admin-form-label">Select Event</label>
          <select
            className="admin-form-input"
            value={selectedEvent}
            onChange={(e) => setSelectedEvent(e.target.value)}
            disabled={loading || events.length === 0}
            style={{
              padding: '0.85rem 1rem',
              fontSize: '0.95rem'
            }}
          >
            {events.length === 0 && (
              <option value="">No events available</option>
            )}
            {events.map((event) => (
              <option key={event.eventId} value={event.eventId}>
                {event.name || event.eventId}
              </option>
            ))}
          </select>
        </div>

        <button
          className="admin-btn admin-btn-primary"
          onClick={() => downloadReport('event-login', selectedEvent)}
          disabled={loading || !selectedEvent}
          style={{
            marginTop: '1rem',
            width: '100%',
            maxWidth: '400px'
          }}
        >
          {loading ? 'Downloading...' : 'Download Event Login Report'}
        </button>

        <p style={{
          color: '#999',
          fontSize: '0.85rem',
          marginTop: '1rem',
          fontStyle: 'italic'
        }}>
          Event report includes Event ID, User Details, Mobile Number, and Login Time
        </p>
      </div>

      {loading && (
        <div style={{
          textAlign: 'center',
          marginTop: '2rem',
          padding: '2rem',
          background: 'rgba(33, 150, 243, 0.05)',
          borderRadius: '12px'
        }}>
          <div className="admin-spinner"></div>
          <p style={{
            color: 'var(--primary-color, #800020)',
            marginTop: '1rem',
            fontWeight: 600
          }}>
            Generating report...
          </p>
        </div>
      )}
    </div>
  );
};

export default ReportManagement;
