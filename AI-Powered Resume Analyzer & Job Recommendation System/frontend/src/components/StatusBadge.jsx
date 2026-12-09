export function StatusBadge({ status }) {
  const value = String(status || '').toUpperCase();

  let badgeClass = 'badge-neutral';
  if (value === 'ANALYZED' || value === 'ACTIVE' || value === 'TRUE') {
    badgeClass = 'badge-green';
  } else if (value === 'UPLOADED' || value === 'MID' || value === 'FULL_TIME') {
    badgeClass = 'badge-blue';
  } else if (value === 'INACTIVE' || value === 'FALSE' || value === 'SENIOR' || value === 'LEAD') {
    badgeClass = 'badge-amber';
  } else if (value === 'FAILED') {
    badgeClass = 'badge-red';
  }

  return <span className={`badge ${badgeClass}`}>{value.replace(/_/g, ' ')}</span>;
}
