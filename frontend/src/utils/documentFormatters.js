const ukDateTimeFormatter = new Intl.DateTimeFormat('uk-UA', {
    dateStyle: 'medium',
    timeStyle: 'medium',
});

export const formatUkDateTime = (value) => {
    if (!value) return '—';
    const parsed = new Date(value);
    if (Number.isNaN(parsed.getTime())) {
        return String(value);
    }
    return ukDateTimeFormatter.format(parsed);
};

export const parseJsonProperties = (props) => {
    if (!props) return null;
    if (typeof props === 'object') return props;
    try {
        return JSON.parse(props);
    } catch {
        return null;
    }
};
