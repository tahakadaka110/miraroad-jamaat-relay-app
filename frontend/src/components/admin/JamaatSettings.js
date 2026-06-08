import React, { useState, useEffect } from 'react';

const JamaatSettings = ({ apiUrl, getAuthHeaders }) => {
  const [settings, setSettings] = useState({
    name: '',
    phone: '',
    email: '',
    logoBase64: ''
  });
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [message, setMessage] = useState({ text: '', success: null });
  const [logoPreview, setLogoPreview] = useState('');

  useEffect(() => {
    fetchSettings();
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

  const fetchSettings = async () => {
    try {
      setLoading(true);
      setError(null);
      const res = await fetch(`${apiUrl}/admin/jamaat-settings`, {
        method: 'GET',
        headers: getAuthHeaders(),
      });

      if (!res.ok) {
        throw new Error(`Server error: ${res.status}`);
      }

      const data = await res.json();
      if (data.success) {
        setSettings(data.settings || {
          name: '',
          phone: '',
          email: '',
          logoBase64: ''
        });
        setLogoPreview(data.settings?.logoBase64 || '');
        setError(null);
      } else {
        setError(data.message || 'Failed to fetch settings');
      }
    } catch (error) {
      console.error('Error fetching settings:', error);
      setError('Unable to load settings. Please check your connection and try again.');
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
        setSettings({ ...settings, logoBase64: base64String });
        setLogoPreview(base64String);
        setMessage({ text: '', success: null });
      };
      reader.readAsDataURL(file);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setMessage({ text: '', success: null });

    try {
      const res = await fetch(`${apiUrl}/admin/jamaat-settings`, {
        method: 'POST',
        headers: getAuthHeaders(),
        body: JSON.stringify(settings)
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'Settings updated successfully', success: true });
      } else {
        setMessage({ text: data.message || 'Failed to update settings', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error updating settings', success: false });
    } finally {
      setLoading(false);
    }
  };

  if (loading && !settings.name) {
    return <div className="admin-loading">Loading settings...</div>;
  }

  return (
    <div className="jamaat-settings">
      <h2>Jamaat Settings</h2>

      {message.text && (
        <div className={`admin-message ${message.success ? 'admin-message-success' : 'admin-message-error'}`}>
          {message.text}
        </div>
      )}

      {error ? (
        <div className="admin-message admin-message-error" style={{ marginTop: '1.5rem' }}>
          <p>{error}</p>
          <button
            className="admin-btn admin-btn-secondary"
            onClick={fetchSettings}
            style={{ marginTop: '1rem' }}
          >
            Retry
          </button>
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="admin-form" style={{ maxWidth: '600px' }}>
        <div className="admin-form-group">
          <label className="admin-form-label">Jamaat Name *</label>
          <input
            type="text"
            className="admin-form-input"
            placeholder="Enter Jamaat Name"
            value={settings.name || ''}
            onChange={(e) => setSettings({ ...settings, name: e.target.value })}
            required
          />
        </div>

        <div className="admin-form-group">
          <label className="admin-form-label">Phone Number</label>
          <input
            type="tel"
            className="admin-form-input"
            placeholder="Enter Phone Number"
            value={settings.phone || ''}
            onChange={(e) => setSettings({ ...settings, phone: e.target.value })}
          />
        </div>

        <div className="admin-form-group">
          <label className="admin-form-label">Email</label>
          <input
            type="email"
            className="admin-form-input"
            placeholder="Enter Email"
            value={settings.email || ''}
            onChange={(e) => setSettings({ ...settings, email: e.target.value })}
          />
        </div>

        <div className="admin-form-group">
          <label className="admin-form-label">Jamaat Logo</label>
          <input
            type="file"
            className="admin-form-input"
            accept="image/*"
            onChange={handleLogoChange}
          />
          <p className="admin-form-hint">Max file size: 2MB. Recommended: Square image (e.g., 500x500px)</p>
        </div>

        {logoPreview && (
          <div className="admin-form-group">
            <label className="admin-form-label">Logo Preview</label>
            <img
              src={logoPreview}
              alt="Logo Preview"
              style={{
                width: '150px',
                height: '150px',
                objectFit: 'contain',
                border: '2px solid var(--shadow-primary, rgba(128, 0, 32, 0.2))',
                borderRadius: '8px',
                padding: '10px',
                background: '#fff'
              }}
            />
          </div>
        )}

        <div className="admin-btn-group">
          <button type="submit" className="admin-btn admin-btn-primary" disabled={loading}>
            {loading ? 'Saving...' : 'Save Settings'}
          </button>
        </div>
      </form>
      )}
    </div>
  );
};

export default JamaatSettings;
