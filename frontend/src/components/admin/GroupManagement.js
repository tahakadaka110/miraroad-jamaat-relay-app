import React, { useState, useEffect } from 'react';

const GroupManagement = ({ apiUrl, getAuthHeaders }) => {
  const [groups, setGroups] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [message, setMessage] = useState({ text: '', success: null });
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [editingGroup, setEditingGroup] = useState(null);
  const [groupForm, setGroupForm] = useState({
    name: '',
    description: ''
  });

  useEffect(() => {
    fetchGroups();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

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
      setLoading(true);
      setError(null);
      const res = await fetch(`${apiUrl}/admin/groups`, {
        headers: getAuthHeaders(),
      });

      if (!res.ok) {
        throw new Error(`Server error: ${res.status}`);
      }

      const data = await res.json();
      if (data.success) {
        setGroups(data.groups || []);
        setError(null);
      } else {
        setError(data.message || 'Failed to fetch groups');
      }
    } catch (error) {
      console.error('Error fetching groups:', error);
      setError('Unable to load groups. Please check your connection and try again.');
    } finally {
      setLoading(false);
    }
  };

  const handleCreateGroup = async (e) => {
    e.preventDefault();
    setLoading(true);
    setMessage({ text: '', success: null });

    try {
      const res = await fetch(`${apiUrl}/admin/groups`, {
        method: 'POST',
        headers: getAuthHeaders(),
        body: JSON.stringify(groupForm)
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'Group created successfully', success: true });
        setShowCreateForm(false);
        setGroupForm({ name: '', description: '' });
        fetchGroups();
      } else {
        setMessage({ text: data.message || 'Failed to create group', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error creating group', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleUpdateGroup = async (e) => {
    e.preventDefault();
    setLoading(true);
    setMessage({ text: '', success: null });

    try {
      const res = await fetch(`${apiUrl}/admin/groups/${editingGroup.groupId}`, {
        method: 'PUT',
        headers: getAuthHeaders(),
        body: JSON.stringify(groupForm)
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'Group updated successfully', success: true });
        setEditingGroup(null);
        setGroupForm({ name: '', description: '' });
        fetchGroups();
      } else {
        setMessage({ text: data.message || 'Failed to update group', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error updating group', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleDeleteGroup = async (groupId) => {
    if (!window.confirm('Delete this group?')) return;

    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/groups/${groupId}`, {
        method: 'DELETE',
        headers: getAuthHeaders(),
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'Group deleted successfully', success: true });
        fetchGroups();
      } else {
        setMessage({ text: data.message || 'Failed to delete group', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error deleting group', success: false });
    } finally {
      setLoading(false);
    }
  };

  const startEdit = (group) => {
    setEditingGroup(group);
    setGroupForm({
      name: group.name,
      description: group.description
    });
    setShowCreateForm(false);
  };

  const handleAssociateAll = async (groupId) => {
    if (!window.confirm('Associate all users to this group?')) return;

    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/groups/${groupId}/associate-all`, {
        method: 'POST',
        headers: getAuthHeaders(),
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: `${data.count} users associated`, success: true });
        fetchGroups();
      } else {
        setMessage({ text: data.message || 'Failed to associate users', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error associating users', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleDisassociateAll = async (groupId) => {
    if (!window.confirm('Disassociate all users from this group?')) return;

    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/groups/${groupId}/disassociate-all`, {
        method: 'POST',
        headers: getAuthHeaders(),
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: `${data.count} users disassociated`, success: true });
        fetchGroups();
      } else {
        setMessage({ text: data.message || 'Failed to disassociate users', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error disassociating users', success: false });
    } finally {
      setLoading(false);
    }
  };

  if (loading && groups.length === 0) {
    return <div className="admin-loading">Loading groups...</div>;
  }

  return (
    <div className="group-management">
      <h2>Manage Groups</h2>

      {message.text && (
        <div className={`admin-message ${message.success ? 'admin-message-success' : 'admin-message-error'}`}>
          {message.text}
        </div>
      )}

      {!showCreateForm && !editingGroup && (
        <>
          {error && !groups.length ? (
            <div className="admin-message admin-message-error" style={{ marginTop: '1.5rem' }}>
              <p>{error}</p>
              <button
                className="admin-btn admin-btn-secondary"
                onClick={fetchGroups}
                style={{ marginTop: '1rem' }}
              >
                Retry
              </button>
            </div>
          ) : (
            <>
              <div className="admin-action-bar">
                <button className="admin-btn admin-btn-primary" onClick={() => setShowCreateForm(true)}>
                  Create Group
                </button>
              </div>

              <div style={{ overflowX: 'auto' }}>
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>Group ID</th>
                    <th>Name</th>
                    <th>Description</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {groups.length === 0 ? (
                    <tr>
                      <td colSpan="4" style={{ textAlign: 'center', padding: '2rem', color: '#8b6f47' }}>
                        No groups found
                      </td>
                    </tr>
                  ) : (
                    groups.map((group) => (
                      <tr key={group.groupId}>
                        <td>{group.groupId}</td>
                        <td>{group.name}</td>
                        <td>{group.description}</td>
                        <td>
                          <div className="table-actions-cell">
                            <button
                              className="table-action-btn table-action-btn-enable"
                              onClick={() => handleAssociateAll(group.groupId)}
                              title="Associate All Users"
                            >
                              Add All
                            </button>
                            <button
                              className="table-action-btn table-action-btn-disable"
                              onClick={() => handleDisassociateAll(group.groupId)}
                              title="Disassociate All Users"
                            >
                              Remove All
                            </button>
                            <button
                              className="table-action-btn table-action-btn-primary"
                              onClick={() => startEdit(group)}
                              title="Edit Group"
                            >
                              Edit
                            </button>
                            {!group.isDefault && (
                              <button
                                className="table-action-btn table-action-btn-danger"
                                onClick={() => handleDeleteGroup(group.groupId)}
                                title="Delete Group"
                              >
                                Delete
                              </button>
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

      {showCreateForm && (
        <form onSubmit={handleCreateGroup} className="admin-form">
          <h3>Create Group</h3>
          <div className="admin-form-group">
            <label className="admin-form-label">Group Name *</label>
            <input
              type="text"
              className="admin-form-input"
              placeholder="Group Name"
              value={groupForm.name}
              onChange={(e) => setGroupForm({ ...groupForm, name: e.target.value })}
              required
            />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Description</label>
            <textarea
              className="admin-form-input"
              placeholder="Description"
              value={groupForm.description}
              onChange={(e) => setGroupForm({ ...groupForm, description: e.target.value })}
              rows={3}
            />
          </div>
          <div className="admin-btn-group">
            <button type="submit" className="admin-btn admin-btn-primary" disabled={loading}>Create</button>
            <button type="button" className="admin-btn admin-btn-secondary" onClick={() => setShowCreateForm(false)}>Cancel</button>
          </div>
        </form>
      )}

      {editingGroup && (
        <form onSubmit={handleUpdateGroup} className="admin-form">
          <h3>Edit Group</h3>
          <div className="admin-form-group">
            <label className="admin-form-label">Group ID</label>
            <input type="text" className="admin-form-input" value={editingGroup.groupId} disabled />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Group Name *</label>
            <input
              type="text"
              className="admin-form-input"
              placeholder="Group Name"
              value={groupForm.name}
              onChange={(e) => setGroupForm({ ...groupForm, name: e.target.value })}
              required
            />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Description</label>
            <textarea
              className="admin-form-input"
              placeholder="Description"
              value={groupForm.description}
              onChange={(e) => setGroupForm({ ...groupForm, description: e.target.value })}
              rows={3}
            />
          </div>
          <div className="admin-btn-group">
            <button type="submit" className="admin-btn admin-btn-primary" disabled={loading}>Update</button>
            <button type="button" className="admin-btn admin-btn-secondary" onClick={() => setEditingGroup(null)}>Cancel</button>
          </div>
        </form>
      )}
    </div>
  );
};

export default GroupManagement;
