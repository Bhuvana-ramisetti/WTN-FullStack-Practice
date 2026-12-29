export default function WiproLogo({ variant = 'light', subtitle = 'EMS & Payroll', size = 'md' }) {
  const isLight = variant === 'light';
  const dim = size === 'lg' ? 42 : size === 'sm' ? 30 : 36;
  const titleSize = size === 'lg' ? 20 : size === 'sm' ? 14 : 16;

  // Stylized geometric ring mark inspired by Wipro's blue, purple, cyan, and magenta palette
  const dots = [
    { cx: 18, cy: 5.5, r: 2.3, fill: '#38bdf8' },
    { cx: 26.8, cy: 9.2, r: 2.2, fill: '#6366f1' },
    { cx: 30.5, cy: 18, r: 2.3, fill: '#a855f7' },
    { cx: 26.8, cy: 26.8, r: 2.2, fill: '#ec4899' },
    { cx: 18, cy: 30.5, r: 2.3, fill: '#f59e0b' },
    { cx: 9.2, cy: 26.8, r: 2.2, fill: '#22c55e' },
    { cx: 5.5, cy: 18, r: 2.3, fill: '#0ea5e9' },
    { cx: 9.2, cy: 9.2, r: 2.2, fill: '#3b82f6' },
  ];

  return (
    <div className="d-flex align-items-center gap-2 min-w-0">
      <svg
        width={dim}
        height={dim}
        viewBox="0 0 36 36"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        className="flex-shrink-0"
        aria-hidden="true"
      >
        <rect
          x="1"
          y="1"
          width="34"
          height="34"
          rx="10"
          fill={isLight ? 'rgba(255,255,255,0.12)' : '#f5f3ff'}
          stroke={isLight ? 'rgba(255,255,255,0.2)' : '#ddd6fe'}
        />
        {dots.map((d, i) => (
          <circle key={i} cx={d.cx} cy={d.cy} r={d.r} fill={d.fill} />
        ))}
        <text
          x="18"
          y="21.5"
          textAnchor="middle"
          fontSize="11.5"
          fontWeight="800"
          fontFamily="Inter, Arial, sans-serif"
          fill={isLight ? '#ffffff' : '#1e1b4b'}
        >
          W
        </text>
      </svg>
      <div className="min-w-0 lh-sm">
        <div
          className="fw-bold text-truncate"
          style={{
            fontSize: titleSize,
            letterSpacing: '-0.02em',
            color: isLight ? '#ffffff' : '#1e1b4b',
          }}
        >
          Wipro <span style={{ fontWeight: 500, opacity: 0.85 }}>Limited</span>
        </div>
        {subtitle && (
          <div
            className="text-truncate"
            style={{
              fontSize: size === 'sm' ? 10 : 11,
              color: isLight ? 'rgba(224, 231, 255, 0.78)' : '#64748b',
              fontWeight: 500,
            }}
          >
            {subtitle}
          </div>
        )}
      </div>
    </div>
  );
}
