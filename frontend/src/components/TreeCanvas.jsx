import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Maximize2, Minimize2, RotateCcw, ZoomIn, ZoomOut } from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';
import { CARD_HEIGHT, CARD_WIDTH, computeTreeLayout } from '../utils/treeLayout';
import PersonCard from './PersonCard';

export default function TreeCanvas({
  people,
  relationships,
  selectedPersonId,
  highlightedPersonIds,
  linkedSelfPersonId,
  relationMap,
  onSelectPerson
}) {
  const { t } = useLanguage();
  const containerRef = useRef(null);
  const [scale, setScale] = useState(1);
  const [pan, setPan] = useState({ x: 24, y: 24 });
  const dragRef = useRef({ active: false, startX: 0, startY: 0, origX: 0, origY: 0, moved: false });

  const layout = useMemo(() => computeTreeLayout(people, relationships), [people, relationships]);

  const fitToView = useCallback(() => {
    const el = containerRef.current;
    if (!el || layout.nodes.length === 0) {
      setScale(1);
      setPan({ x: 20, y: 20 });
      return;
    }
    const rect = el.getBoundingClientRect();
    const minX = Math.min(...layout.nodes.map((n) => n.x));
    const maxX = Math.max(...layout.nodes.map((n) => n.x + CARD_WIDTH));
    const minY = Math.min(...layout.nodes.map((n) => n.y));
    const maxY = Math.max(...layout.nodes.map((n) => n.y + CARD_HEIGHT));

    const contentW = Math.max(240, maxX - minX + 80);
    const contentH = Math.max(200, maxY - minY + 80);

    const fitScale = Math.min(1.05, Math.max(0.38, Math.min(rect.width / contentW, rect.height / contentH)));
    const centerX = (rect.width - (maxX - minX) * fitScale) / 2 - minX * fitScale;
    const centerY = Math.max(24, (rect.height - (maxY - minY) * fitScale) / 2 - minY * fitScale);

    setScale(Number(fitScale.toFixed(2)));
    setPan({ x: Math.round(centerX), y: Math.round(centerY) });
  }, [layout.nodes]);

  useEffect(() => {
    fitToView();
  }, [fitToView]);

  const zoomBy = (delta) => {
    setScale((prev) => Number(Math.min(1.8, Math.max(0.35, prev + delta)).toFixed(2)));
  };

  const handlePointerDown = (e) => {
    if (e.target.closest('button')) return;
    dragRef.current = {
      active: true,
      startX: e.clientX,
      startY: e.clientY,
      origX: pan.x,
      origY: pan.y,
      moved: false
    };
  };

  const handlePointerMove = (e) => {
    if (!dragRef.current.active) return;
    const dx = e.clientX - dragRef.current.startX;
    const dy = e.clientY - dragRef.current.startY;
    if (Math.abs(dx) > 3 || Math.abs(dy) > 3) {
      dragRef.current.moved = true;
    }
    setPan({
      x: dragRef.current.origX + dx,
      y: dragRef.current.origY + dy
    });
  };

  const handlePointerUp = () => {
    dragRef.current.active = false;
  };

  const handleWheel = (e) => {
    if (!e.ctrlKey && Math.abs(e.deltaY) < 4) return;
    e.preventDefault();
    const delta = e.deltaY < 0 ? 0.1 : -0.1;
    zoomBy(delta);
  };

  if (people.length === 0) {
    return (
      <div className="min-h-[380px] rounded-3xl border-2 border-dashed border-cream-300 bg-white flex flex-col items-center justify-center p-8 text-center">
        <p className="text-lg font-medium text-slate-700 max-w-md">{t('tree.emptyTree')}</p>
      </div>
    );
  }

  return (
    <div className="relative w-full h-[62vh] min-h-[440px] max-h-[760px] rounded-3xl border border-cream-200 bg-cream-100/70 overflow-hidden shadow-inner">
      {/* Elder-friendly Zoom & View Controls */}
      <div className="absolute bottom-3 right-3 z-20 flex flex-wrap items-center gap-1.5 bg-white/95 backdrop-blur p-1.5 rounded-2xl border border-cream-200 shadow-md">
        <button
          type="button"
          onClick={() => zoomBy(-0.15)}
          aria-label={t('tree.zoomOut')}
          title={t('tree.zoomOut')}
          className="min-w-[44px] min-h-[44px] px-2.5 rounded-xl hover:bg-cream-100 flex items-center justify-center text-slate-800"
        >
          <ZoomOut className="w-5 h-5" />
        </button>
        <span className="px-2 text-xs font-bold text-slate-700 min-w-[48px] text-center">
          {Math.round(scale * 100)}%
        </span>
        <button
          type="button"
          onClick={() => zoomBy(0.15)}
          aria-label={t('tree.zoomIn')}
          title={t('tree.zoomIn')}
          className="min-w-[44px] min-h-[44px] px-2.5 rounded-xl hover:bg-cream-100 flex items-center justify-center text-slate-800"
        >
          <ZoomIn className="w-5 h-5" />
        </button>
        <button
          type="button"
          onClick={fitToView}
          className="min-h-[44px] px-3 rounded-xl bg-sage-50 hover:bg-sage-100 text-sage-700 text-xs font-bold flex items-center gap-1"
        >
          <Maximize2 className="w-4 h-4" aria-hidden="true" />
          <span className="hidden sm:inline">{t('tree.fitView')}</span>
        </button>
        <button
          type="button"
          onClick={() => {
            setScale(1);
            setPan({ x: 30, y: 30 });
          }}
          aria-label={t('tree.resetView')}
          title={t('tree.resetView')}
          className="min-w-[44px] min-h-[44px] px-2.5 rounded-xl hover:bg-cream-100 flex items-center justify-center text-slate-700"
        >
          <RotateCcw className="w-4 h-4" />
        </button>
      </div>

      {/* Interactive Pan/Zoom Stage */}
      <div
        ref={containerRef}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerUp}
        onPointerCancel={handlePointerUp}
        onWheel={handleWheel}
        style={{ touchAction: 'none' }}
        className="w-full h-full cursor-grab active:cursor-grabbing relative overflow-hidden"
      >
        {/* Subtle warm dot grid background */}
        <div
          className="absolute inset-0 pointer-events-none opacity-45"
          style={{
            backgroundImage: 'radial-gradient(#C8B89E 1.25px, transparent 1.25px)',
            backgroundSize: '24px 24px'
          }}
        />

        <div
          style={{
            width: `${layout.width}px`,
            height: `${layout.height}px`,
            transform: `translate(${pan.x}px, ${pan.y}px) scale(${scale})`,
            transformOrigin: '0 0'
          }}
          className="relative will-change-transform"
        >
          <svg
            width={layout.width}
            height={layout.height}
            className="absolute inset-0 pointer-events-none"
          >
            {layout.edges.map((edge) => {
              if (edge.kind === 'SPOUSE') {
                return (
                  <g key={edge.id}>
                    <line
                      x1={edge.x1}
                      y1={edge.y1}
                      x2={edge.x2}
                      y2={edge.y2}
                      stroke="#D97248"
                      strokeWidth="3"
                    />
                    <circle
                      cx={(edge.x1 + edge.x2) / 2}
                      cy={(edge.y1 + edge.y2) / 2}
                      r="5"
                      fill="#FFF5EE"
                      stroke="#D97248"
                      strokeWidth="2.5"
                    />
                  </g>
                );
              }
              if (edge.kind === 'PARENT_CHILD') {
                const midY = edge.y1 + (edge.y2 - edge.y1) * 0.52;
                const d = `M ${edge.x1} ${edge.y1} L ${edge.x1} ${midY} L ${edge.x2} ${midY} L ${edge.x2} ${edge.y2}`;
                return (
                  <path
                    key={edge.id}
                    d={d}
                    fill="none"
                    stroke="#3B8461"
                    strokeWidth="2.75"
                    strokeLinejoin="round"
                  />
                );
              }
              // Extended kin (grandparent, uncle/aunt, sibling without parent, cousin)
              const cx = (edge.x1 + edge.x2) / 2;
              const cy = Math.min(edge.y1, edge.y2) - 24;
              const d =
                edge.kind === 'SIBLING' || edge.kind === 'COUSIN'
                  ? `M ${edge.x1} ${edge.y1} Q ${cx} ${cy} ${edge.x2} ${edge.y2}`
                  : `M ${edge.x1} ${edge.y1} C ${edge.x1} ${(edge.y1 + edge.y2) / 2}, ${edge.x2} ${(edge.y1 + edge.y2) / 2}, ${edge.x2} ${edge.y2}`;
              return (
                <path
                  key={edge.id}
                  d={d}
                  fill="none"
                  stroke="#1D5F8A"
                  strokeWidth="2"
                  strokeDasharray="6 5"
                />
              );
            })}
          </svg>

          {layout.nodes.map((node) => (
            <PersonCard
              key={node.person.id}
              person={node.person}
              x={node.x}
              y={node.y}
              isSelected={selectedPersonId === node.person.id}
              isHighlighted={highlightedPersonIds.has(node.person.id)}
              isSelf={linkedSelfPersonId === node.person.id}
              relationKey={relationMap.get(node.person.id)}
              onSelect={onSelectPerson}
            />
          ))}
        </div>
      </div>
    </div>
  );
}
