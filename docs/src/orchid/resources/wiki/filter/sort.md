# `sort`
The `sort` filter will sort a list, or an array of `Comparable` objects. The items of the list must implement `Comparable`.
```twig
{% for user in users | sort %}
	{{ user.name }}
{% endfor %}
```