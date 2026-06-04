import React, { useState, useEffect } from 'react';

const AdminManagement = ({ apiUrl, getAuthHeaders }) => {
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState({ text: '', success: null });
  const [showCreateForm, setShowCreateForm] = useState(false);

  const [adminForm, setAdminForm] = useState({
    itsNumber: '',
    name: '',
    password: ''
  });

  // Auto-dismiss messages after 3 seconds
  useEffect(() => {
    if (message.text) {
      const timer = setTimeout(() => {
        setMessage({ text: '', success: null });
      }, 3000);
      return () => clearTimeout(timer);
    }
  }, [message]);

  const handleCreateAdmin = async (e) => {
    e.preventDefault();
    setLoading(true);
    setMessage({ text: '', success: null });

    try {
      const res = await fetch(`${apiUrl}/admin/create-admin`, {
        method: 'POST',
        headers: getAuthHeaders(),
        body: JSON.stringify(adminForm)
      });

      const data = await res.json();

      if (data.success) {
        setMessage({ text: `Admin user "${adminForm.name}" (ITS: ${adminForm.itsNumber}) created successfully!`, success: true });
        setAdminForm({ itsNumber: '', name: '', password: '' });
        setTimeout(() => {
          setShowCreateForm(false);
        }, 2000);
      } else {
        setMessage({ text: data.message || 'Failed to create admin user. Please try again.', success: false });
      }
    } catch (error) {
      console.error('Error creating admin:', error);
      setMessage({ text: 'Network error. Please check your connection and try again.', success: false });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="admin-management">
      <h2>Manage Admins</h2>

      {!showCreateForm && (
        <div style={{ display: 'flex', gap: '1rem', marginBottom: '1.5rem' }}>
          <button
            className="bulk-action-btn bulk-action-btn-create"
            onClick={() => setShowCreateForm(true)}
          >
            Create Admin User
          </button>
        </div>
      )}

      {showCreateForm && (
        <>
          {message.text && (
            <div className={`admin-message ${message.success ? 'admin-message-success' : 'admin-message-error'}`}>
              {message.text}
            </div>
          )}

          <form onSubmit={handleCreateAdmin} className="admin-form">
          <h3>Create Admin User</h3>
          <div className="admin-form-group">
            <label className="admin-form-label">ITS Number *</label>
            <input
              type="text"
              className="admin-form-input"
              placeholder="ITS Number"
              value={adminForm.itsNumber}
              onChange={(e) => setAdminForm({ ...adminForm, itsNumber: e.target.value })}
              required
            />
          </div>

          <div className="admin-form-group">
            <label className="admin-form-label">Name *</label>
            <input
              type="text"
              className="admin-form-input"
              placeholder="Name"
              value={adminForm.name}
              onChange={(e) => setAdminForm({ ...adminForm, name: e.target.value })}
              required
            />
          </div>

          <div className="admin-form-group">
            <label className="admin-form-label">Password *</label>
            <input
              type="password"
              className="admin-form-input"
              placeholder="Password"
              value={adminForm.password}
              onChange={(e) => setAdminForm({ ...adminForm, password: e.target.value })}
              required
              minLength={6}
            />
            <small style={{ color: '#999', fontSize: '0.75rem', marginTop: '0.4rem', display: 'block', fontStyle: 'italic' }}>
              Use a strong password (min. 6 characters)
            </small>
          </div>

          <div className="admin-btn-group">
            <button type="submit" className="admin-btn admin-btn-primary" disabled={loading}>
              {loading ? 'Creating...' : 'Create'}
            </button>
            <button
              type="button"
              className="admin-btn admin-btn-secondary"
              onClick={() => {
                setShowCreateForm(false);
                setAdminForm({ itsNumber: '', name: '', password: '' });
                setMessage({ text: '', success: null });
              }}
            >
              Cancel
            </button>
          </div>
        </form>
        </>
      )}
    </div>
  );
};

export default AdminManagement;
