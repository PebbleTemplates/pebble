# `defined`
The `defined` test checks whether a variable or attribute exists and has a non-null value.
Even with `strictVariables` enabled, a missing variable or attribute returns `false` here.

```twig
{% if context.car.name is defined %}Car: {{ context.car.name }}{% else %}No car{% endif %}
```

The values `false`, `0` and an empty string are all defined. Use `is not defined` to check
for a missing or null value.
