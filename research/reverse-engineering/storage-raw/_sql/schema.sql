.headers on
.mode list
SELECT '### '||type||' | '||name||' | '||tbl_name;
SELECT sql FROM sqlite_master WHERE sql IS NOT NULL ORDER BY CASE type WHEN 'table' THEN 0 WHEN 'index' THEN 1 ELSE 2 END, name;
