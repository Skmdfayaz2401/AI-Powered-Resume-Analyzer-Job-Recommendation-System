import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Eye, FileUp, RefreshCw, Trash2 } from 'lucide-react';
import { resumeApi } from '../api/resumeApi';
import { StatusBadge } from '../components/StatusBadge';

function formatBytes(bytes) {
  if (!bytes) return '0 KB';
  const kb = bytes / 1024;
  return kb < 1024 ? `${Math.round(kb)} KB` : `${(kb / 1024).toFixed(2)} MB`;
}

function formatDate(iso) {
  if (!iso) return '—';
  return new Date(iso).toLocaleDateString(undefined, {
    year: 'numeric',
    month: 'short',
    day: 'numeric'
  });
}

export function ResumesPage() {
  const [resumes, setResumes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [statusMessage, setStatusMessage] = useState('');

  const [title, setTitle] = useState('');
  const [selectedFile, setSelectedFile] = useState(null);
  const [runAnalysis, setRunAnalysis] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [busyId, setBusyId] = useState(null);

  const loadResumes = async () => {
    setLoading(true);
    setError('');
    try {
      const list = await resumeApi.list();
      setResumes(list);
    } catch (err) {
      setError(err.message || 'Failed to load resumes.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadResumes();
  }, []);

  const handleUpload = async (e) => {
    e.preventDefault();
    setError('');
    setStatusMessage('');

    if (!selectedFile) {
      setError('Please select a PDF resume file to upload.');
      return;
    }

    if (!selectedFile.name.toLowerCase().endsWith('.pdf')) {
      setError('Only PDF files (.pdf) are supported.');
      return;
    }

    setUploading(true);
    try {
      await resumeApi.upload({
        file: selectedFile,
        title,
        analyze: runAnalysis
      });
      setTitle('');
      setSelectedFile(null);
      e.target.reset();
      setStatusMessage(
        runAnalysis
          ? 'Resume uploaded and analyzed successfully.'
          : 'Resume uploaded and text extracted.'
      );
      await loadResumes();
    } catch (err) {
      setError(err.message || 'Resume upload or analysis failed.');
      await loadResumes();
    } finally {
      setUploading(false);
    }
  };

  const handleReanalyze = async (resumeId) => {
    setError('');
    setStatusMessage('');
    setBusyId(resumeId);
    try {
      await resumeApi.analyze(resumeId);
      setStatusMessage('AI resume analysis updated.');
      await loadResumes();
    } catch (err) {
      setError(err.message || 'AI analysis failed.');
    } finally {
      setBusyId(null);
    }
  };

  const handleDelete = async (resumeId) => {
    if (!window.confirm('Delete this resume and its associated job match records?')) {
      return;
    }
    setError('');
    setStatusMessage('');
    setBusyId(resumeId);
    try {
      await resumeApi.remove(resumeId);
      setResumes((prev) => prev.filter((r) => r.id !== resumeId));
      setStatusMessage('Resume deleted.');
    } catch (err) {
      setError(err.message || 'Unable to delete resume.');
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="stack">
      <div className="page-header">
        <div>
          <h1>Resumes</h1>
          <p className="page-subtitle">Upload PDF resumes, extract text with Apache PDFBox, and run AI skill & quality analysis.</p>
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {statusMessage && <div className="alert alert-success">{statusMessage}</div>}

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Upload New Resume (PDF)</h2>
        </div>

        <form onSubmit={handleUpload}>
          <div className="grid-2">
            <div className="form-group">
              <label className="form-label" htmlFor="resume-title">Resume title (optional)</label>
              <input
                id="resume-title"
                type="text"
                className="form-input"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="e.g. Java Backend Resume 2026"
                maxLength={150}
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="resume-file">PDF file (max 10 MB)</label>
              <input
                id="resume-file"
                type="file"
                accept=".pdf,application/pdf"
                className="form-input"
                onChange={(e) => setSelectedFile(e.target.files?.[0] || null)}
                required
              />
            </div>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12 }}>
            <label style={{ display: 'inline-flex', alignItems: 'center', gap: 8, cursor: 'pointer', fontSize: 13 }}>
              <input
                type="checkbox"
                checked={runAnalysis}
                onChange={(e) => setRunAnalysis(e.target.checked)}
              />
              Run AI resume analysis immediately after upload
            </label>

            <button type="submit" className="btn btn-primary" disabled={uploading}>
              <FileUp size={15} />
              <span>{uploading ? 'Processing PDF...' : 'Upload Resume'}</span>
            </button>
          </div>
        </form>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Your Resumes</h2>
        </div>

        {loading ? (
          <div className="empty-state">Loading resumes...</div>
        ) : resumes.length === 0 ? (
          <div className="empty-state">
            <strong>No resumes found</strong>
            <p>Upload your first PDF resume above to get started.</p>
          </div>
        ) : (
          <div className="table-container">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Title</th>
                  <th>File</th>
                  <th>Status</th>
                  <th>Score</th>
                  <th>Level</th>
                  <th>Skills</th>
                  <th>Uploaded</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {resumes.map((resume) => (
                  <tr key={resume.id}>
                    <td>
                      <Link to={`/resumes/${resume.id}`} style={{ fontWeight: 500 }}>
                        {resume.title}
                      </Link>
                    </td>
                    <td>
                      <div>{resume.originalFilename}</div>
                      <span className="form-hint">{formatBytes(resume.fileSizeBytes)}</span>
                    </td>
                    <td>
                      <StatusBadge status={resume.analysisStatus} />
                    </td>
                    <td>{resume.overallScore !== null ? `${resume.overallScore}/100` : '—'}</td>
                    <td>{resume.experienceLevel || '—'}</td>
                    <td>{resume.skillCount}</td>
                    <td>{formatDate(resume.uploadedAt)}</td>
                    <td>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <Link
                          to={`/resumes/${resume.id}`}
                          className="btn btn-secondary btn-sm"
                          style={{ textDecoration: 'none' }}
                          title="View analysis"
                        >
                          <Eye size={13} />
                          <span>View</span>
                        </Link>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => handleReanalyze(resume.id)}
                          disabled={busyId === resume.id}
                          title="Run AI analysis"
                        >
                          <RefreshCw size={13} />
                          <span>{busyId === resume.id ? 'Analyzing...' : 'Analyze'}</span>
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger btn-sm"
                          onClick={() => handleDelete(resume.id)}
                          disabled={busyId === resume.id}
                          title="Delete resume"
                        >
                          <Trash2 size={13} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
