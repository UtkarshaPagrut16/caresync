/** Vertical bar chart drawn with SVG. data = [{ label, value }] */
export default function BarChart({ data, height = 200, ariaLabel }) {
  const max = Math.max(1, ...data.map((d) => d.value));
  const width = 560;
  const padTop = 24;
  const padBottom = 34;
  const chartHeight = height - padTop - padBottom;
  const slot = width / data.length;
  const barWidth = Math.min(46, slot * 0.55);

  return (
    <svg className="bar-chart" viewBox={`0 0 ${width} ${height}`} role="img" aria-label={ariaLabel}>
      {[0, 0.5, 1].map((f) => (
        <line
          key={f}
          x1="0"
          x2={width}
          y1={padTop + chartHeight * (1 - f)}
          y2={padTop + chartHeight * (1 - f)}
          className="chart-grid"
        />
      ))}
      {data.map((d, i) => {
        const h = (d.value / max) * chartHeight;
        const x = i * slot + (slot - barWidth) / 2;
        const y = padTop + chartHeight - h;
        return (
          <g key={d.label}>
            <rect x={x} y={y} width={barWidth} height={Math.max(h, d.value > 0 ? 2 : 0)} rx="6" className="chart-bar">
              <title>{`${d.label}: ${d.value}`}</title>
            </rect>
            <text x={x + barWidth / 2} y={y - 6} textAnchor="middle" className="chart-value">
              {d.value}
            </text>
            <text x={x + barWidth / 2} y={height - 12} textAnchor="middle" className="chart-label">
              {d.label}
            </text>
          </g>
        );
      })}
    </svg>
  );
}
