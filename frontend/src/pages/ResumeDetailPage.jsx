import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Download, RefreshCw, Target } from 'lucide-react';
import { resumeApi } from '../api/resumeApi';
import { matchApi } from '../api/matchApi';
import { StatusBadge } from '../components/StatusBadge';

export function ResumeDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();

  const [resume, setResume] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busyAction, setBusyAction] = useState('');

  const loadDetail = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await resumeApi.getById(id);
      setResume(data);
    } catch (err) {
      setError(err.message || 'Unable to load resume details.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDetail();
  }, [id]);

  const handleAnalyze = async () => {
    setError('');
    setBusyAction('analyze');
    try {
      const updated = await resumeApi.analyze(id);
      setResume(updated);
    } catch (err) {
      setError(err.message || 'AI analysis failed.');
    } finally {
      setBusyAction('');
    }
  };

  const handleComputeMatches = async () => {
    setError('');
    setBusyAction('match');
    try {
      await matchApi.computeForResume(id);
      navigate(`/recommendations?resumeId=${id}`);
    } catch (err) {
      setError(err.message || 'Failed to compute job recommendations.');
      setBusyAction('');
    }
  };

  const handleDownloadPdf = async () => {
    setError('');
    try {
      const blob = await resumeApi.downloadPdfBlob(id);
      const url = URL.createObjectURL(blob);
      window.open(url, '_blank', 'noopener,noreferrer');
      setTimeout(() => URL.revokeObjectURL(url), 60000);
    } catch (err) {
      setError(err.message || 'Unable to open PDF file.');
    }
  };

  if (loading) {
    return <div className="card">Loading resume analysis...</div>;
  }

  if (!resume) {
    return (
      <div className="stack">
        {error && <div className="alert alert-error">{error}</div>}
        <Link to="/resumes" className="btn btn-secondary" style={{ width: 'fit-content', textDecoration: 'none' }}>
          <ArrowLeft size={14} /> Back to Resumes
        </Link>
      </div>
    );
  }

  const analysis = resume.analysis;

  return (
    <div className="stack">
      <div className="page-header">
        <div>
          <Link to="/resumes" className="form-hint" style={{ display: 'inline-flex', alignItems: 'center', gap: 4, marginBottom: 6 }}>
            <ArrowLeft size={13} /> Back to Resumes
          </Link>
          <h1>{resume.title}</h1>
          <p className="page-subtitle">
            File: {resume.originalFilename} &middot; Status: <StatusBadge status={resume.analysisStatus} />
          </p>
        </div>

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <button type="button" className="btn btn-secondary" onClick={handleDownloadPdf}>
            <Download size={15} />
            <span>Open PDF</span>
          </button>
          <button
            type="button"
            className="btn btn-secondary"
            onClick={handleAnalyze}
            disabled={busyAction !== ''}
          >
            <RefreshCw size={15} />
            <span>{busyAction === 'analyze' ? 'Analyzing...' : 'Re-run AI Analysis'}</span>
          </button>
          <button
            type="button"
            className="btn btn-primary"
            onClick={handleComputeMatches}
            disabled={busyAction !== ''}
          >
            <Target size={15} />
            <span>{busyAction === 'match' ? 'Matching Jobs...' : 'Find Matching Jobs'}</span>
          </button>
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {analysis ? (
        <>
          <div className="stats-grid">
            <div className="stat-card">
              <div className="stat-label">Overall Resume Score</div>
              <div className="stat-value">{analysis.overallScore}/100</div>
              <div className="progress-bar-track" style={{ marginTop: 8 }}>
                <div className="progress-bar-fill" style={{ width: `${analysis.overallScore}%` }} />
              </div>
            </div>
            <div className="stat-card">
              <div className="stat-label">Estimated Level</div>
              <div className="stat-value" style={{ fontSize: 20 }}>{analysis.experienceLevel}</div>
              <div className="stat-meta">Based on role & responsibilities</div>
            </div>
            <div className="stat-card">
              <div className="stat-label">Skills Extracted</div>
              <div className="stat-value">{resume.skills.length}</div>
              <div className="stat-meta">Technical & domain skills</div>
            </div>
            <div className="stat-card">
              <div className="stat-label">AI Engine</div>
              <div className="stat-value" style={{ fontSize: 16 }}>{analysis.llmModel || 'Configured LLM'}</div>
              <div className="stat-meta">{analysis.llmProvider || 'LLM'}</div>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Executive Summary</h2>
            </div>
            <p style={{ color: 'var(--color-text-secondary)' }}>{analysis.summary}</p>
          </div>

          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Identified Technical Skills ({resume.skills.length})</h2>
            </div>
            {resume.skills.length === 0 ? (
              <p className="form-hint">No skills extracted.</p>
            ) : (
              <div className="tag-list">
                {resume.skills.map((skill) => (
                  <span key={skill.id} className="badge badge-blue">
                    {skill.name}
                  </span>
                ))}
              </div>
            )}
          </div>

          <div className="grid-2">
            <div className="card">
              <div className="card-header">
                <h2 className="card-title">Key Strengths</h2>
              </div>
              {analysis.strengths.length === 0 ? (
                <p className="form-hint">No strengths listed.</p>
              ) : (
                <ul className="bullet-list">
                  {analysis.strengths.map((item, idx) => (
                    <li key={idx}>{item}</li>
                  ))}
                </ul>
              )}
            </div>

            <div className="card">
              <div className="card-header">
                <h2 className="card-title">Improvement Suggestions</h2>
              </div>
              {analysis.improvementSuggestions.length === 0 ? (
                <p className="form-hint">No improvement suggestions listed.</p>
              ) : (
                <ul className="bullet-list">
                  {analysis.improvementSuggestions.map((item, idx) => (
                    <li key={idx}>{item}</li>
                  ))}
                </ul>
              )}
            </div>
          </div>

          {analysis.missingSections.length > 0 && (
            <div className="card">
              <div className="card-header">
                <h2 className="card-title">Missing or Weak Resume Sections</h2>
              </div>
              <div className="tag-list">
                {analysis.missingSections.map((section, idx) => (
                  <span key={idx} className="badge badge-amber">{section}</span>
                ))}
              </div>
            </div>
          )}
        </>
      ) : (
        <div className="alert alert-info">
          This resume has not been analyzed by AI yet. Click <strong>Re-run AI Analysis</strong> above to extract skills and suggestions.
        </div>
      )}

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Extracted PDF Text</h2>
        </div>
        <pre
          style={{
            margin: 0,
            whiteSpace: 'pre-wrap',
            fontFamily: 'inherit',
            fontSize: 13,
            color: 'var(--color-text-secondary)',
            maxHeight: 320,
            overflowY: 'auto',
            backgroundColor: 'var(--color-bg)',
            padding: 14,
            borderRadius: 'var(--radius-sm)',
            border: '1px solid var(--color-border)'
          }}
        >
          {resume.extractedText}
        </pre>
      </div>
    </div>
  );
}
