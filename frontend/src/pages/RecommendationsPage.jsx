import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { RefreshCw } from 'lucide-react';
import { resumeApi } from '../api/resumeApi';
import { matchApi } from '../api/matchApi';

export function RecommendationsPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const initialResumeId = searchParams.get('resumeId') || '';

  const [resumes, setResumes] = useState([]);
  const [selectedResumeId, setSelectedResumeId] = useState(initialResumeId);
  const [matches, setMatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [computing, setComputing] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;

    async function loadResumes() {
      setLoading(true);
      setError('');
      try {
        const list = await resumeApi.list();
        if (!active) return;
        setResumes(list);

        const targetId = initialResumeId || (list[0] ? String(list[0].id) : '');
        setSelectedResumeId(targetId);

        if (targetId) {
          const existing = await matchApi.listForResume(targetId);
          if (active) setMatches(existing);
        }
      } catch (err) {
        if (active) setError(err.message || 'Unable to load recommendations.');
      } finally {
        if (active) setLoading(false);
      }
    }

    loadResumes();
    return () => {
      active = false;
    };
  }, []);

  const handleResumeChange = async (nextId) => {
    setSelectedResumeId(nextId);
    setSearchParams(nextId ? { resumeId: nextId } : {});
    setError('');
    if (!nextId) {
      setMatches([]);
      return;
    }
    setLoading(true);
    try {
      const existing = await matchApi.listForResume(nextId);
      setMatches(existing);
    } catch (err) {
      setError(err.message || 'Failed to load matches for selected resume.');
    } finally {
      setLoading(false);
    }
  };

  const handleCompute = async () => {
    if (!selectedResumeId) return;
    setError('');
    setComputing(true);
    try {
      const computed = await matchApi.computeForResume(selectedResumeId);
      setMatches(computed);
    } catch (err) {
      setError(err.message || 'Failed to compute job recommendations.');
    } finally {
      setComputing(false);
    }
  };

  return (
    <div className="stack">
      <div className="page-header">
        <div>
          <h1>Job Recommendations</h1>
          <p className="page-subtitle">Personalized job rankings based on extracted resume skills, missing gaps, and AI fit evaluation.</p>
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="card">
        <div className="toolbar" style={{ marginBottom: 0 }}>
          <label className="form-label" htmlFor="rec-resume-select" style={{ marginRight: 4 }}>
            Active Resume:
          </label>
          <select
            id="rec-resume-select"
            className="form-select"
            style={{ maxWidth: 320 }}
            value={selectedResumeId}
            onChange={(e) => handleResumeChange(e.target.value)}
            disabled={resumes.length === 0}
          >
            {resumes.length === 0 ? (
              <option value="">No resumes uploaded</option>
            ) : (
              resumes.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.title} ({r.analysisStatus})
                </option>
              ))
            )}
          </select>

          <button
            type="button"
            className="btn btn-primary"
            onClick={handleCompute}
            disabled={!selectedResumeId || computing}
          >
            <RefreshCw size={14} />
            <span>{computing ? 'Matching Jobs...' : 'Compute Recommendations'}</span>
          </button>
        </div>
      </div>

      {resumes.length === 0 && !loading ? (
        <div className="card empty-state">
          <strong>No resumes available</strong>
          <p>
            <Link to="/resumes">Upload a PDF resume</Link> first to generate personalized job recommendations.
          </p>
        </div>
      ) : loading ? (
        <div className="card empty-state">Loading recommendations...</div>
      ) : matches.length === 0 ? (
        <div className="card empty-state">
          <strong>No recommendations generated for this resume yet</strong>
          <p>Click <strong>Compute Recommendations</strong> above to score all active job postings against your resume.</p>
        </div>
      ) : (
        <div className="table-container">
          <table className="data-table">
            <thead>
              <tr>
                <th>Job Role</th>
                <th>Match %</th>
                <th>Matched Skills</th>
                <th>Missing Skills</th>
                <th>Assessment</th>
              </tr>
            </thead>
            <tbody>
              {matches.map((match) => (
                <tr key={match.id}>
                  <td style={{ minWidth: 200 }}>
                    <Link to={`/jobs/${match.jobId}`} style={{ fontWeight: 600 }}>
                      {match.jobTitle}
                    </Link>
                    <div className="form-hint">
                      {match.company} &middot; {match.location}
                    </div>
                  </td>
                  <td style={{ minWidth: 120 }}>
                    <div style={{ fontWeight: 700, marginBottom: 4 }}>{match.matchPercentage}%</div>
                    <div className="progress-bar-track">
                      <div className="progress-bar-fill" style={{ width: `${match.matchPercentage}%` }} />
                    </div>
                    <div className="form-hint" style={{ marginTop: 4 }}>
                      Skills: {match.skillMatchPercentage}%
                      {match.aiFitScore !== null ? ` · AI: ${match.aiFitScore}%` : ''}
                    </div>
                  </td>
                  <td>
                    <div className="tag-list">
                      {match.matchedSkills.length === 0 ? (
                        <span className="form-hint">None</span>
                      ) : (
                        match.matchedSkills.map((skill) => (
                          <span key={skill} className="badge badge-green">{skill}</span>
                        ))
                      )}
                    </div>
                  </td>
                  <td>
                    <div className="tag-list">
                      {match.missingSkills.length === 0 ? (
                        <span className="badge badge-neutral">None</span>
                      ) : (
                        match.missingSkills.map((skill) => (
                          <span key={skill} className="badge badge-red">{skill}</span>
                        ))
                      )}
                    </div>
                  </td>
                  <td style={{ maxWidth: 300, color: 'var(--color-text-secondary)' }}>
                    {match.recommendationNote}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
