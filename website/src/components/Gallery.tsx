import { useCallback, useEffect, useRef, useState } from "react";

export interface Slide { img: string; alt: string; label: string; title: string; text: string; }
interface Props { slides: Slide[]; }

/**
 * Screenshot rail whose button index is authoritative: tapping a control sets the index
 * immediately and locks scroll-derived recomputation until the programmatic scroll settles,
 * so the last slides stay reachable (the failure mode of deriving the index from scroll
 * position while smooth-scrolling). Manual drags snap to the nearest slide on release.
 */
export default function Gallery({ slides }: Props) {
  const railRef = useRef<HTMLDivElement>(null);
  const lockRef = useRef(false);
  const lockTimer = useRef<number | undefined>(undefined);
  const [index, setIndex] = useState(0);

  const step = useCallback(() => {
    const rail = railRef.current;
    if (!rail || rail.children.length === 0) return 0;
    const first = rail.children[0] as HTMLElement;
    const gap = parseFloat(getComputedStyle(rail).columnGap) || 0;
    return first.offsetWidth + gap;
  }, []);

  const goTo = useCallback((i: number) => {
    const rail = railRef.current;
    const clamped = Math.max(0, Math.min(slides.length - 1, i));
    setIndex(clamped);
    if (!rail) return;
    lockRef.current = true;
    window.clearTimeout(lockTimer.current);
    rail.scrollTo({ left: clamped * step(), behavior: "smooth" });
    lockTimer.current = window.setTimeout(() => { lockRef.current = false; }, 700);
  }, [slides.length, step]);

  useEffect(() => () => window.clearTimeout(lockTimer.current), []);

  const onScroll = () => {
    if (lockRef.current) return;
    const rail = railRef.current;
    if (!rail) return;
    const w = step();
    if (w <= 0) return;
    const nearest = Math.max(0, Math.min(slides.length - 1, Math.round(rail.scrollLeft / w)));
    setIndex((prev) => (prev === nearest ? prev : nearest));
  };

  const current = slides[index];
  return (
    <div className="gallery-shell">
      <div className="gallery-rail" ref={railRef} onScroll={onScroll} aria-label="IronPulse screenshots">
        {slides.map((s) => (
          <figure className="slide" key={s.label}>
            <div className="phone">
              <span className="side-btn power" />
              <span className="side-btn vol" />
              <span className="side-btn left" />
              <div className="phone-screen"><img src={s.img} alt={s.alt} loading="lazy" /></div>
            </div>
            <figcaption className="slide-text">
              <h3>{s.title}</h3>
              <p>{s.text}</p>
            </figcaption>
          </figure>
        ))}
      </div>
      <div className="gallery-controls">
        <button type="button" className="gbtn" aria-label="Previous screenshot" disabled={index === 0} onClick={() => goTo(index - 1)}>‹</button>
        <div className="gallery-dots" role="tablist" aria-label="Choose screenshot">
          {slides.map((s, i) => (
            <button type="button" key={s.label} role="tab" aria-selected={i === index} aria-label={s.label} className={i === index ? "active" : ""} onClick={() => goTo(i)} />
          ))}
        </div>
        <button type="button" className="gbtn" aria-label="Next screenshot" disabled={index === slides.length - 1} onClick={() => goTo(index + 1)}>›</button>
      </div>
      <p className="slide-text" style={{ textAlign: "center", marginTop: 10 }} aria-live="polite">
        <span className="mono" style={{ color: "var(--accent-2)" }}>{current.label}</span> — {index + 1} of {slides.length}
      </p>
    </div>
  );
}
