import { describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import SlotPicker from '../components/SlotPicker.jsx';

const slots = [
  { startTime: '09:00', endTime: '09:30', available: false, status: 'PAST' },
  { startTime: '09:30', endTime: '10:00', available: false, status: 'BOOKED' },
  { startTime: '10:00', endTime: '10:30', available: true, status: 'AVAILABLE' },
];

describe('SlotPicker', () => {
  it('disables booked and past slots and selects an available one', () => {
    const onSelect = vi.fn();
    render(<SlotPicker slots={slots} selected="" onSelect={onSelect} />);
    expect(screen.getByRole('option', { name: '9:00 am' })).toBeDisabled();
    expect(screen.getByRole('option', { name: '9:30 am' })).toBeDisabled();
    fireEvent.click(screen.getByRole('option', { name: '10:00 am' }));
    expect(onSelect).toHaveBeenCalledWith('10:00');
  });
});
