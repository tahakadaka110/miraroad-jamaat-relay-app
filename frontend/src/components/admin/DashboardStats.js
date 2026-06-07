import React, { useState, useEffect } from 'react';

const DashboardStats = ({ apiUrl, getAuthHeaders }) => {
  const [stats, setStats] = useState({
    totalUsers: 0,
    activeStreams: 0,
    todayLogins: 0,
    activeUsers: 0,
    enabledUsers: 0,
    disabledUsers: 0,
    todayEventLogins: {},
  });
  const [events, setEvents] = useState([]);
  const [eventMap, setEventMap] = useState({}); // Map of eventId to event name
  const [selectedEvent, setSelectedEvent] = useState(''); // Empty by default
  const [selectedTodayEvent, setSelectedTodayEvent] = useState(''); // Empty by default - For today's login report dropdown
  const [loading, setLoading] = useState(true);
  const [reportLoading, setReportLoading] = useState(false);
  const [error, setError] = useState(null);
  const [reportMessage, setReportMessage] = useState({ text: '', type: '' });
  const reportsEnabled = process.env.REACT_APP_REPORTS_ENABLED === 'true';

  const fetchStats = async () => {
    try {
      setLoading(true);
      setError(null);
      const res = await fetch(`${apiUrl}/admin/dashboard-stats`, {
        method: 'GET',
        headers: getAuthHeaders(),
      });

      if (!res.ok) {
        throw new Error(`Server error: ${res.status}`);
      }

      const data = await res.json();
      if (data.success) {
        setStats(data.stats);
      } else {
        setError(data.message || 'Failed to fetch statistics');
      }
    } catch (error) {
      console.error('Error fetching stats:', error);
      setError('Unable to load statistics. Please try again later.');
    } finally {
      setLoading(false);
    }
  };

  const fetchEvents = async () => {
    try {
      const res = await fetch(`${apiUrl}/admin/events`, {
        method: 'GET',
        headers: getAuthHeaders(),
      });

      if (res.ok) {
        const data = await res.json();
        if (data.success && data.events) {
          console.log('Fetched events:', data.events); // Debug log
          setEvents(data.events);
          // Create event map for quick lookup
          const map = {};
          data.events.forEach(event => {
            map[event.eventId] = event.title || event.eventId;
          });
          setEventMap(map);
          // Don't set default selected events - let user choose
        }
      }
    } catch (error) {
      console.error('Error fetching events:', error);
    }
  };

  const downloadReport = async (reportType, eventId = null) => {
    setReportLoading(true);
    setReportMessage({ text: '', type: '' });

    try {
      let url = `${apiUrl}/admin/reports/${reportType}`;
      if (reportType === 'event-login' && eventId) {
        url = `${apiUrl}/admin/reports/event-login/${eventId}`;
      } else if (reportType === 'today-login' && eventId) {
        url = `${apiUrl}/admin/reports/today-login/${eventId}`;
      }

      const res = await fetch(url, {
        method: 'GET',
        headers: getAuthHeaders(),
      });

      if (!res.ok) {
        const errorData = await res.json();
        setReportMessage({
          text: errorData.message || 'Failed to download report',
          type: 'error'
        });
        setReportLoading(false);
        // Clear error message after 5 seconds
        setTimeout(() => {
          setReportMessage({ text: '', type: '' });
        }, 5000);
        return;
      }

      const contentDisposition = res.headers.get('Content-Disposition');
      let filename = 'report.xlsx';
      if (contentDisposition) {
        const filenameMatch = contentDisposition.match(/filename="?(.+)"?/);
        if (filenameMatch) {
          filename = filenameMatch[1];
        }
      }

      const blob = await res.blob();
      const downloadUrl = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = downloadUrl;
      link.download = filename;
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      window.URL.revokeObjectURL(downloadUrl);

      setReportMessage({
        text: 'Report downloaded successfully!',
        type: 'success'
      });

      // Reset event selections after successful download
      setSelectedEvent('');
      setSelectedTodayEvent('');

      // Clear success message after 3 seconds
      setTimeout(() => {
        setReportMessage({ text: '', type: '' });
      }, 3000);

    } catch (error) {
      console.error('Error downloading report:', error);
      setReportMessage({
        text: 'Error downloading report. Please try again.',
        type: 'error'
      });
      // Clear error message after 5 seconds
      setTimeout(() => {
        setReportMessage({ text: '', type: '' });
      }, 5000);
    } finally {
      setReportLoading(false);
    }
  };

  useEffect(() => {
    const abortController = new AbortController();

    const fetchStatsWithAbort = async () => {
      try {
        setLoading(true);
        setError(null);
        const res = await fetch(`${apiUrl}/admin/dashboard-stats`, {
          method: 'GET',
          headers: getAuthHeaders(),
          signal: abortController.signal
        });

        if (!res.ok) {
          throw new Error(`Server error: ${res.status}`);
        }

        const data = await res.json();
        if (data.success) {
          setStats(data.stats);
        } else {
          setError(data.message || 'Failed to fetch statistics');
        }
      } catch (error) {
        if (error.name === 'AbortError') {
          return;
        }
        console.error('Error fetching stats:', error);
        setError('Unable to load statistics. Please try again later.');
      } finally {
        setLoading(false);
      }
    };

    const fetchData = async () => {
      await fetchEvents(); // Fetch events first
      await fetchStatsWithAbort(); // Then fetch stats
    };

    fetchData();

    return () => {
      abortController.abort();
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  if (loading) {
    return <div className="admin-loading">Loading statistics...</div>;
  }

  if (error) {
    return (
      <div className="admin-dashboard-error">
        <div className="admin-message admin-message-error">
          <p>{error}</p>
          <button
            className="admin-btn admin-btn-secondary"
            onClick={fetchStats}
            style={{ marginTop: '1rem' }}
          >
            Retry
          </button>
        </div>
      </div>
    );
  }

  return (
    <section className="admin-stats-section">
      <h2 style={{
        color: '#b28545',
        fontSize: '1.3rem',
        fontWeight: 600,
        marginBottom: '1.5rem'
      }}>
        Dashboard Statistics
      </h2>

      <div className="admin-stats-grid">
        {/* Total Users Card */}
        <div className="admin-stat-card" style={{
          background: 'linear-gradient(135deg, rgba(178, 133, 69, 0.12) 0%, rgba(205, 154, 91, 0.08) 100%)',
          border: '1px solid rgba(178, 133, 69, 0.2)',
          boxShadow: '0 4px 15px rgba(178, 133, 69, 0.12)'
        }}>
          <div className="admin-stat-content">
            <div className="admin-stat-label" style={{
              color: '#8b6f47',
              fontSize: '0.85rem',
              fontWeight: 700,
              textTransform: 'uppercase',
              letterSpacing: '0.5px'
            }}>
              Total Users
            </div>
            <div className="admin-stat-value" style={{
              color: '#b28545',
              fontSize: '2.8rem',
              fontWeight: 700,
              marginTop: '0.5rem'
            }}>
              {stats.totalUsers}
            </div>
          </div>
        </div>

        {/* Enabled Users Card */}
        <div className="admin-stat-card" style={{
          background: 'linear-gradient(135deg, rgba(178, 133, 69, 0.1) 0%, rgba(205, 154, 91, 0.06) 100%)',
          border: '1px solid rgba(178, 133, 69, 0.18)',
          boxShadow: '0 4px 15px rgba(178, 133, 69, 0.1)'
        }}>
          <div className="admin-stat-content">
            <div className="admin-stat-label" style={{
              color: '#8b6f47',
              fontSize: '0.85rem',
              fontWeight: 700,
              textTransform: 'uppercase',
              letterSpacing: '0.5px'
            }}>
              Enabled Users
            </div>
            <div className="admin-stat-value" style={{
              color: '#9a7139',
              fontSize: '2.8rem',
              fontWeight: 700,
              marginTop: '0.5rem'
            }}>
              {stats.enabledUsers}
            </div>
          </div>
        </div>

        {/* Disabled Users Card */}
        <div className="admin-stat-card" style={{
          background: 'linear-gradient(135deg, rgba(139, 111, 71, 0.08) 0%, rgba(139, 111, 71, 0.04) 100%)',
          border: '1px solid rgba(139, 111, 71, 0.2)',
          boxShadow: '0 4px 15px rgba(139, 111, 71, 0.1)'
        }}>
          <div className="admin-stat-content">
            <div className="admin-stat-label" style={{
              color: '#8b6f47',
              fontSize: '0.85rem',
              fontWeight: 700,
              textTransform: 'uppercase',
              letterSpacing: '0.5px'
            }}>
              Disabled Users
            </div>
            <div className="admin-stat-value" style={{
              color: '#6d5838',
              fontSize: '2.8rem',
              fontWeight: 700,
              marginTop: '0.5rem'
            }}>
              {stats.disabledUsers}
            </div>
          </div>
        </div>

        {/* Active Users Card */}
        <div className="admin-stat-card" style={{
          background: 'linear-gradient(135deg, rgba(205, 154, 91, 0.12) 0%, rgba(178, 133, 69, 0.08) 100%)',
          border: '1px solid rgba(205, 154, 91, 0.25)',
          boxShadow: '0 4px 15px rgba(205, 154, 91, 0.12)'
        }}>
          <div className="admin-stat-content">
            <div className="admin-stat-label" style={{
              color: '#8b6f47',
              fontSize: '0.85rem',
              fontWeight: 700,
              textTransform: 'uppercase',
              letterSpacing: '0.5px'
            }}>
              Active Users
            </div>
            <div className="admin-stat-value" style={{
              color: '#cd9a5b',
              fontSize: '2.8rem',
              fontWeight: 700,
              marginTop: '0.5rem'
            }}>
              {stats.activeUsers}
            </div>
          </div>
        </div>

        {/* Today's Login Stats - Single Tile with Event Breakdown */}
        {events.length > 0 && (() => {
          // Filter events that have login activity today
          const activeEvents = events.filter(event =>
            stats.todayEventLogins && stats.todayEventLogins[event.eventId] > 0
          );

          // Always show the tile
          return (
            <div className="admin-stat-card" style={{
              gridColumn: 'span 2',
              background: 'linear-gradient(135deg, rgba(178, 133, 69, 0.15) 0%, rgba(205, 154, 91, 0.08) 100%)',
              border: '2px solid rgba(178, 133, 69, 0.25)',
              boxShadow: '0 6px 20px rgba(178, 133, 69, 0.18)',
              minHeight: '140px'
            }}>
              <div className="admin-stat-content" style={{ width: '100%' }}>
                <div className="admin-stat-label" style={{
                  color: '#8b6f47',
                  fontSize: '0.95rem',
                  fontWeight: 700,
                  textTransform: 'uppercase',
                  letterSpacing: '0.8px',
                  marginBottom: '1rem'
                }}>
                  Today's Login Activity
                </div>
                {activeEvents.length > 0 ? (
                  <div style={{ marginTop: '0.75rem' }}>
                    {activeEvents.map((event, index) => (
                      <div key={event.eventId} style={{
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                        padding: '0.75rem 1rem',
                        marginBottom: index < activeEvents.length - 1 ? '0.5rem' : '0',
                        background: 'rgba(255, 255, 255, 0.8)',
                        borderRadius: '8px',
                        border: '1px solid rgba(178, 133, 69, 0.15)',
                        transition: 'all 0.2s ease',
                        boxShadow: '0 2px 6px rgba(178, 133, 69, 0.08)'
                      }}>
                        <span style={{
                          fontSize: '0.95rem',
                          color: '#8b6f47',
                          fontWeight: 600
                        }}>
                          {event.title || event.eventId}
                        </span>
                        <span style={{
                          fontSize: '1.4rem',
                          color: '#b28545',
                          fontWeight: 700,
                          minWidth: '40px',
                          textAlign: 'right'
                        }}>
                          {stats.todayEventLogins[event.eventId]}
                        </span>
                      </div>
                    ))}
                  </div>
                ) : (
                  <div style={{
                    marginTop: '1rem',
                    fontSize: '0.95rem',
                    color: '#8b6f47',
                    fontStyle: 'italic',
                    textAlign: 'center',
                    padding: '1.5rem',
                    background: 'rgba(255, 255, 255, 0.6)',
                    borderRadius: '8px',
                    border: '1px dashed rgba(178, 133, 69, 0.25)',
                    fontWeight: 500
                  }}>
                    No login activity today
                  </div>
                )}
              </div>
            </div>
          );
        })()}
      </div>

      {/* Reports Section */}
      {reportsEnabled && (
        <div style={{ marginTop: '3rem' }}>
          <div style={{
            background: 'rgba(255, 255, 255, 0.95)',
            backdropFilter: 'blur(10px)',
            borderRadius: '12px',
            padding: '2rem',
            border: '1px solid rgba(178, 133, 69, 0.1)',
            boxShadow: '0 2px 8px rgba(0, 0, 0, 0.05)'
          }}>
            <h2 style={{
              color: '#b28545',
              fontSize: '1.3rem',
              fontWeight: 700,
              marginBottom: '0.5rem',
              letterSpacing: '0.3px'
            }}>
              Download Reports
            </h2>
            <p style={{
              color: '#666',
              marginBottom: '2rem',
              fontSize: '0.95rem',
              lineHeight: '1.6'
            }}>
              Export user and event data in Excel format for analysis
            </p>

            {reportMessage.text && (
              <div
                className={`admin-message admin-message-${reportMessage.type}`}
                style={{
                  marginBottom: '1.5rem',
                  borderRadius: '8px',
                  padding: '1rem'
                }}
              >
                {reportMessage.text}
              </div>
            )}

            {/* User Reports */}
            <div style={{ marginBottom: '2rem' }}>
              <h3 style={{
                color: '#b28545',
                fontSize: '1.1rem',
                fontWeight: 600,
                marginBottom: '1rem',
                letterSpacing: '0.3px'
              }}>
                User Reports
              </h3>

              <div style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))',
                gap: '1rem'
              }}>
                <button
                  onClick={() => downloadReport('total-users')}
                  disabled={reportLoading}
                  className="admin-btn admin-btn-primary"
                >
                  Total Users
                </button>

                <button
                  onClick={() => downloadReport('enabled-users')}
                  disabled={reportLoading}
                  className="admin-btn admin-btn-primary"
                >
                  Enabled Users
                </button>

                <button
                  onClick={() => downloadReport('disabled-users')}
                  disabled={reportLoading}
                  className="admin-btn admin-btn-primary"
                >
                  Disabled Users
                </button>

                <button
                  onClick={() => downloadReport('active-users')}
                  disabled={reportLoading}
                  className="admin-btn admin-btn-primary"
                >
                  Active Users
                </button>
              </div>
            </div>

            {/* Today's Login Reports */}
            <div style={{ marginBottom: '2rem' }}>
              <h3 style={{
                color: '#b28545',
                fontSize: '1.1rem',
                fontWeight: 600,
                marginBottom: '1rem',
                letterSpacing: '0.3px'
              }}>
                Today's Login Reports
              </h3>

              <div className="admin-form-group">
                <label className="admin-form-label">Select Event</label>
                <select
                  className="admin-form-input"
                  value={selectedTodayEvent}
                  onChange={(e) => setSelectedTodayEvent(e.target.value)}
                  disabled={reportLoading || events.length === 0}
                  style={{
                    maxWidth: '500px'
                  }}
                >
                  <option value="">-- Select an event --</option>
                  {events.map((event) => (
                    <option key={event.eventId} value={event.eventId}>
                      {event.title || event.eventId}
                    </option>
                  ))}
                </select>
              </div>

              <button
                className="admin-btn admin-btn-primary"
                onClick={() => downloadReport('today-login', selectedTodayEvent)}
                disabled={reportLoading || !selectedTodayEvent}
                style={{
                  marginTop: '1rem',
                  maxWidth: '500px'
                }}
              >
                {reportLoading ? 'Downloading...' : 'Download'}
              </button>
            </div>

            {/* Event-Based Login Report (All Time) */}
            <div>
              <h3 style={{
                color: '#b28545',
                fontSize: '1.1rem',
                fontWeight: 600,
                marginBottom: '1rem',
                letterSpacing: '0.3px'
              }}>
                Event Login Report (All Time)
              </h3>

              <div className="admin-form-group">
                <label className="admin-form-label">Select Event</label>
                <select
                  className="admin-form-input"
                  value={selectedEvent}
                  onChange={(e) => setSelectedEvent(e.target.value)}
                  disabled={reportLoading || events.length === 0}
                  style={{
                    maxWidth: '500px'
                  }}
                >
                  <option value="">-- Select an event --</option>
                  {events.map((event) => (
                    <option key={event.eventId} value={event.eventId}>
                      {event.title || event.eventId}
                    </option>
                  ))}
                </select>
              </div>

              <button
                className="admin-btn admin-btn-primary"
                onClick={() => downloadReport('event-login', selectedEvent)}
                disabled={reportLoading || !selectedEvent}
                style={{
                  marginTop: '1rem',
                  maxWidth: '500px'
                }}
              >
                {reportLoading ? 'Downloading...' : 'Download'}
              </button>
            </div>

            {reportLoading && (
              <div style={{
                textAlign: 'center',
                marginTop: '2rem',
                padding: '2rem',
                background: 'rgba(178, 133, 69, 0.05)',
                borderRadius: '12px',
                border: '1px solid rgba(178, 133, 69, 0.1)'
              }}>
                <div className="admin-spinner"></div>
                <p style={{
                  color: '#b28545',
                  marginTop: '1rem',
                  fontWeight: 600,
                  fontSize: '0.95rem'
                }}>
                  Generating Excel report...
                </p>
              </div>
            )}
          </div>
        </div>
      )}

      <style jsx>{`
        .admin-stats-section {
          margin-bottom: 30px;
        }
      `}</style>
    </section>
  );
};

export default DashboardStats;
