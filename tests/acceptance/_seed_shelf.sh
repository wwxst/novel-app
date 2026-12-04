#!/system/bin/sh
# Acceptance fixture: seed the replica bookshelf with 3 existing mock books so the
# grid / multi-select UI can be exercised (there is no working in-app "add to shelf").
DB=/data/data/com.example.novelreplica/databases/replica.db
NOW=$(date +%s)
for pair in "9000000000000000001:0" "9000000000000000002:1" "9000000000000000003:2"; do
  BID=${pair%%:*}
  IDX=${pair##*:}
  sqlite3 "$DB" "INSERT OR REPLACE INTO bookshelf (book_id,add_type,add_bookshelf_time_sec,is_pinned,pinned_time,is_asterisked,is_chased_updates,booklist_id,sort_index,last_read_time,updated_at) VALUES ('$BID',0,$NOW,0,0,0,0,'',$IDX,$NOW,$NOW);"
done
sqlite3 "$DB" "select book_id,sort_index from bookshelf order by sort_index;"
echo FIXTURE_DONE
