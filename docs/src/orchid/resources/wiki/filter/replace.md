# `replace`
The 'replace' filter formats a given string by replacing the placeholders (placeholders are free-form):
```twig
{{ "I like %this% and %that%." | replace({'%this%': foo, '%that%': "bar"}) }}
```

All placeholders are replaced at once, so the replaced text is not searched for placeholders again. If several
placeholders match at the same position, the longest one is used:
```twig
{{ "1,234.56" | replace({',': '.', '.': ','}) }}
{# outputs 1.234,56 #}
```

## Arguments
- placeholders to replace