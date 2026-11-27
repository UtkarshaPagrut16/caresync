import Icon from './Icon.jsx';

export default function SearchInput({ value, onChange, placeholder = 'Search...', label = 'Search' }) {
  return (
    <div className="search-input">
      <Icon name="search" size={16} />
      <input
        type="search"
        aria-label={label}
        value={value}
        placeholder={placeholder}
        onChange={(e) => onChange(e.target.value)}
      />
    </div>
  );
}
