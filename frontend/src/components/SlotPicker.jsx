import { formatTime } from '../utils/formatters.js';

/** Grid of time-slot buttons. Booked and past slots are disabled. */
export default function SlotPicker({ slots, selected, onSelect, readOnly = false }) {
  return (
    <div className="slot-grid" role="listbox" aria-label="Available time slots">
      {slots.map((slot) => {
        const isSelected = selected === slot.startTime;
        return (
          <button
            key={slot.startTime}
            type="button"
            role="option"
            aria-selected={isSelected}
            className={`slot slot-${slot.status.toLowerCase()} ${isSelected ? 'slot-selected' : ''}`}
            disabled={readOnly || !slot.available}
            onClick={() => onSelect && onSelect(slot.startTime)}
            title={slot.status === 'AVAILABLE' ? 'Available' : slot.status === 'BOOKED' ? 'Already booked' : 'Time has passed'}
          >
            {formatTime(slot.startTime)}
          </button>
        );
      })}
    </div>
  );
}
