import { useEffect, useState } from 'react';
import { userApi } from '../api/userApi';
import { useAuth } from '../context/AuthContext';

export function ProfilePage() {
  const { user, setUser } = useAuth();

  const [profileForm, setProfileForm] = useState({
    fullName: '',
    headline: '',
    targetRole: '',
    yearsOfExperience: 0,
    location: '',
    phone: ''
  });
  const [profileMsg, setProfileMsg] = useState('');
  const [profileErr, setProfileErr] = useState('');
  const [savingProfile, setSavingProfile] = useState(false);

  const [passwordForm, setPasswordForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: ''
  });
  const [passwordMsg, setPasswordMsg] = useState('');
  const [passwordErr, setPasswordErr] = useState('');
  const [savingPassword, setSavingPassword] = useState(false);

  useEffect(() => {
    if (user) {
      setProfileForm({
        fullName: user.fullName || '',
        headline: user.headline || '',
        targetRole: user.targetRole || '',
        yearsOfExperience: user.yearsOfExperience ?? 0,
        location: user.location || '',
        phone: user.phone || ''
      });
    }
  }, [user]);

  const handleProfileSave = async (e) => {
    e.preventDefault();
    setProfileMsg('');
    setProfileErr('');

    if (profileForm.fullName.trim().length < 2) {
      setProfileErr('Full name must be at least 2 characters.');
      return;
    }

    setSavingProfile(true);
    try {
      const updated = await userApi.updateProfile({
        fullName: profileForm.fullName.trim(),
        headline: profileForm.headline.trim() || null,
        targetRole: profileForm.targetRole.trim() || null,
        yearsOfExperience: Number(profileForm.yearsOfExperience) || 0,
        location: profileForm.location.trim() || null,
        phone: profileForm.phone.trim() || null
      });
      setUser(updated);
      setProfileMsg('Profile details updated.');
    } catch (err) {
      setProfileErr(err.message || 'Unable to update profile.');
    } finally {
      setSavingProfile(false);
    }
  };

  const handlePasswordSave = async (e) => {
    e.preventDefault();
    setPasswordMsg('');
    setPasswordErr('');

    if (!passwordForm.currentPassword) {
      setPasswordErr('Please enter your current password.');
      return;
    }
    if (passwordForm.newPassword.length < 8) {
      setPasswordErr('New password must be at least 8 characters.');
      return;
    }
    if (passwordForm.newPassword !== passwordForm.confirmPassword) {
      setPasswordErr('New passwords do not match.');
      return;
    }

    setSavingPassword(true);
    try {
      await userApi.changePassword({
        currentPassword: passwordForm.currentPassword,
        newPassword: passwordForm.newPassword
      });
      setPasswordForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
      setPasswordMsg('Password changed successfully.');
    } catch (err) {
      setPasswordErr(err.message || 'Failed to change password.');
    } finally {
      setSavingPassword(false);
    }
  };

  return (
    <div className="stack">
      <div className="page-header">
        <div>
          <h1>Profile Settings</h1>
          <p className="page-subtitle">Manage your candidate details, target role, and account password.</p>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Personal & Career Details</h2>
          </div>

          {profileErr && <div className="alert alert-error">{profileErr}</div>}
          {profileMsg && <div className="alert alert-success">{profileMsg}</div>}

          <form onSubmit={handleProfileSave}>
            <div className="form-group">
              <label className="form-label" htmlFor="prof-email">Email</label>
              <input
                id="prof-email"
                type="email"
                className="form-input"
                value={user?.email || ''}
                disabled
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="prof-name">Full name</label>
              <input
                id="prof-name"
                type="text"
                className="form-input"
                value={profileForm.fullName}
                onChange={(e) => setProfileForm((p) => ({ ...p, fullName: e.target.value }))}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="prof-headline">Professional headline</label>
              <input
                id="prof-headline"
                type="text"
                className="form-input"
                value={profileForm.headline}
                onChange={(e) => setProfileForm((p) => ({ ...p, headline: e.target.value }))}
                placeholder="e.g. Full-Stack Java & React Developer"
              />
            </div>

            <div className="grid-2">
              <div className="form-group">
                <label className="form-label" htmlFor="prof-target">Target role</label>
                <input
                  id="prof-target"
                  type="text"
                  className="form-input"
                  value={profileForm.targetRole}
                  onChange={(e) => setProfileForm((p) => ({ ...p, targetRole: e.target.value }))}
                  placeholder="e.g. Senior Backend Engineer"
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="prof-yoe">Years of experience</label>
                <input
                  id="prof-yoe"
                  type="number"
                  min={0}
                  max={60}
                  className="form-input"
                  value={profileForm.yearsOfExperience}
                  onChange={(e) => setProfileForm((p) => ({ ...p, yearsOfExperience: e.target.value }))}
                />
              </div>
            </div>

            <div className="grid-2">
              <div className="form-group">
                <label className="form-label" htmlFor="prof-location">Location</label>
                <input
                  id="prof-location"
                  type="text"
                  className="form-input"
                  value={profileForm.location}
                  onChange={(e) => setProfileForm((p) => ({ ...p, location: e.target.value }))}
                  placeholder="e.g. Bengaluru, India"
                />
              </div>

              <div className="form-group">
                <label className="form-label" htmlFor="prof-phone">Phone</label>
                <input
                  id="prof-phone"
                  type="text"
                  className="form-input"
                  value={profileForm.phone}
                  onChange={(e) => setProfileForm((p) => ({ ...p, phone: e.target.value }))}
                />
              </div>
            </div>

            <button type="submit" className="btn btn-primary" disabled={savingProfile}>
              {savingProfile ? 'Saving...' : 'Save Changes'}
            </button>
          </form>
        </div>

        <div className="card" style={{ height: 'fit-content' }}>
          <div className="card-header">
            <h2 className="card-title">Change Password</h2>
          </div>

          {passwordErr && <div className="alert alert-error">{passwordErr}</div>}
          {passwordMsg && <div className="alert alert-success">{passwordMsg}</div>}

          <form onSubmit={handlePasswordSave}>
            <div className="form-group">
              <label className="form-label" htmlFor="pwd-current">Current password</label>
              <input
                id="pwd-current"
                type="password"
                className="form-input"
                value={passwordForm.currentPassword}
                onChange={(e) => setPasswordForm((p) => ({ ...p, currentPassword: e.target.value }))}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="pwd-new">New password</label>
              <input
                id="pwd-new"
                type="password"
                className="form-input"
                value={passwordForm.newPassword}
                onChange={(e) => setPasswordForm((p) => ({ ...p, newPassword: e.target.value }))}
                placeholder="Minimum 8 characters"
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="pwd-confirm">Confirm new password</label>
              <input
                id="pwd-confirm"
                type="password"
                className="form-input"
                value={passwordForm.confirmPassword}
                onChange={(e) => setPasswordForm((p) => ({ ...p, confirmPassword: e.target.value }))}
                required
              />
            </div>

            <button type="submit" className="btn btn-secondary" disabled={savingPassword}>
              {savingPassword ? 'Updating...' : 'Update Password'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
