# Category migration

Problems and videos can have one main category and multiple subcategories under it.
Migration V31 preserves existing assignments and stops if a problem has tags under
more than one main category. It does not delete or choose between those tags.
Before deploying, run this read-only query against the target database:

```sql
SELECT tags.problem_id, array_agg(DISTINCT coalesce(c.parent_id, c.id)) AS main_category_ids
FROM (
    SELECT problem_id, category_id FROM problem_categories
    UNION
    SELECT id, category_id FROM problems WHERE category_id IS NOT NULL
) tags
JOIN categories c ON c.id = tags.category_id
GROUP BY tags.problem_id
HAVING count(DISTINCT coalesce(c.parent_id, c.id)) > 1;
```

Resolve any returned assignments with the content owner before deployment, and
take a database backup. Deploy the backend migration before the frontend that
uses the new video category API.
