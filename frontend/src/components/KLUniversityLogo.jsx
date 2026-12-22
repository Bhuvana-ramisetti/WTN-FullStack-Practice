import React from 'react';

export default function KLUniversityLogo({ size = 44, light = true }) {
  return (
    <div
      style={{
        width: size,
        height: size,
        borderRadius: 12,
        background: light
          ? 'linear-gradient(135deg, #ffffff 0%, #fce7f3 100%)'
          : 'linear-gradient(135deg, #7a0026 0%, #9d174d 100%)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        boxShadow: '0 6px 18px rgba(92, 0, 28, 0.28)',
        border: light ? '1.5px solid rgba(252, 231, 243, 0.9)' : '1.5px solid rgba(255,255,255,0.2)',
        flexShrink: 0,
      }}
    >
      <svg
        width={Math.round(size * 0.7)}
        height={Math.round(size * 0.7)}
        viewBox="0 0 40 40"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-label="KL University Crest"
      >
        <path
          d="M20 3L6 8.5V19.2C6 27.9 12 35.1 20 37.5C28 35.1 34 27.9 34 19.2V8.5L20 3Z"
          fill={light ? '#7A0026' : '#FFFFFF'}
        />
        <path
          d="M20 6L9 10.3V19.1C9 26.1 13.7 32 20 34.1C26.3 32 31 26.1 31 19.1V10.3L20 6Z"
          stroke={light ? '#FBCFE8' : '#881337'}
          strokeWidth="1.4"
        />
        <text
          x="20"
          y="23.5"
          textAnchor="middle"
          fill={light ? '#FFFFFF' : '#7A0026'}
          fontSize="12.5"
          fontWeight="800"
          fontFamily="Inter, Arial, sans-serif"
          letterSpacing="0.5"
        >
          KL
        </text>
      </svg>
    </div>
  );
}
