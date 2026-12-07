import React from 'react';
import { Star } from 'lucide-react';

interface StarRatingInputProps {
  value: number;
  onChange: (rating: number) => void;
  disabled?: boolean;
}

export const StarRatingInput: React.FC<StarRatingInputProps> = ({ value, onChange, disabled = false }) => {
  return (
    <div className="flex items-center justify-center gap-2" role="radiogroup" aria-label="Star rating">
      {[1, 2, 3, 4, 5].map((star) => {
        const active = star <= value;
        return (
          <button
            key={star}
            type="button"
            disabled={disabled}
            onClick={() => onChange(star)}
            aria-label={`${star} star${star > 1 ? 's' : ''}`}
            className="rounded-lg p-1.5 transition-transform hover:scale-110 disabled:opacity-50"
          >
            <Star
              className={`h-8 w-8 ${
                active ? 'fill-amber-400 text-amber-400' : 'text-slate-300'
              }`}
            />
          </button>
        );
      })}
    </div>
  );
};

