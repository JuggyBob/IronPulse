import { useEffect, useRef } from "react";

interface Props { base: string; }

function Phone({ img, alt, className }: { img: string; alt: string; className?: string }) {
  return (
    <div className={"phone " + (className ?? "")}>
      <span className="side-btn power" />
      <span className="side-btn vol" />
      <span className="side-btn left" />
      <div className="phone-screen">
        <img src={img} alt={alt} loading="eager" />
      </div>
    </div>
  );
}

export default function HeroPhones({ base }: Props) {
  const tiltRef = useRef<HTMLDivElement>(null);
  useEffect(() => {
    const el = tiltRef.current;
    if (!el) return;
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    let raf = 0;
    const onMove = (e: PointerEvent) => {
      cancelAnimationFrame(raf);
      raf = requestAnimationFrame(() => {
        const r = el.getBoundingClientRect();
        const x = (e.clientX - r.left) / Math.max(r.width, 1) - 0.5;
        const y = (e.clientY - r.top) / Math.max(r.height, 1) - 0.5;
        el.style.transition = "transform 0.08s linear";
        el.style.transform = "rotateY(" + (x * 7).toFixed(2) + "deg) rotateX(" + (-y * 6).toFixed(2) + "deg)";
      });
    };
    const onLeave = () => {
      cancelAnimationFrame(raf);
      el.style.transition = "transform 0.7s cubic-bezier(0.22, 1, 0.36, 1)";
      el.style.transform = "rotateY(0deg) rotateX(0deg)";
    };
    window.addEventListener("pointermove", onMove, { passive: true });
    el.addEventListener("pointerleave", onLeave);
    return () => {
      window.removeEventListener("pointermove", onMove);
      el.removeEventListener("pointerleave", onLeave);
      cancelAnimationFrame(raf);
    };
  }, []);
  return (
    <div className="hero-phones" aria-label="IronPulse screenshots in phone frames">
      <div className="phone-tilt" ref={tiltRef}>
        <Phone className="phone--back-left" img={base + "screenshots/03-routine-editor.webp"} alt="" />
        <Phone className="phone--back-right" img={base + "screenshots/05-progress-chart.webp"} alt="" />
        <Phone className="phone--front" img={base + "screenshots/01-home.webp"} alt="IronPulse home screen with today’s workout, training numbers and streak" />
      </div>
      <div className="float-chip chip-a">
        <span className="dot" />
        <span>1,334 exercises<small>Animated, instructed, in 8 languages</small></span>
      </div>
      <div className="float-chip chip-b">
        <span className="dot" />
        <span>Works fully offline<small>No account · no tracking · no server copy</small></span>
      </div>
    </div>
  );
}
