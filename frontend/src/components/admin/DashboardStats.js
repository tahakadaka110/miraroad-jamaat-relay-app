import React, { useState, useEffect } from 'react';

const DashboardStats = ({ apiUrl, getAuthHeaders }) => {
  const [stats, setStats] = useState({
    totalUsers: 0,
    activeStreams: 0,
    todayLogins: 0,
    activeUsers: 0,
    enabledUsers: 0,
    disabledUsers: 0,
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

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

    fetchStatsWithAbort();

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
    <section className="admin-stats-grid">
      <div className="admin-stat-card">
        <div className="admin-stat-content">
          <div className="admin-stat-label">Total Users</div>
          <div className="admin-stat-value">{stats.totalUsers}</div>
        </div>
      </div>
      <div className="admin-stat-card">
        <div className="admin-stat-content">
          <div className="admin-stat-label">Enabled Users</div>
          <div className="admin-stat-value">{stats.enabledUsers}</div>
        </div>
      </div>
      <div className="admin-stat-card">
        <div className="admin-stat-content">
          <div className="admin-stat-label">Disabled Users</div>
          <div className="admin-stat-value">{stats.disabledUsers}</div>
        </div>
      </div>
      <div className="admin-stat-card">
        <div className="admin-stat-content">
          <div className="admin-stat-label">Today Logins</div>
          <div className="admin-stat-value">{stats.todayLogins}</div>
        </div>
      </div>
      <div className="admin-stat-card">
        <div className="admin-stat-content">
          <div className="admin-stat-label">Active Users</div>
          <div className="admin-stat-value">{stats.activeUsers}</div>
        </div>
      </div>
    </section>
  );
};

export default DashboardStats;
