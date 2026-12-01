SELECT t.name AS thread, s.name, ROUND((s.ts - p.start_ts)/1e6, 2) AS since_process_ms,
       ROUND(s.dur/1e6, 3) AS ms
FROM slice s JOIN thread_track tt ON s.track_id = tt.id
JOIN thread t USING(utid) JOIN process p USING(upid)
WHERE p.name = 'com.mitun.sonora' AND t.name LIKE 'sonora-wallpa%' AND s.dur >= 0
ORDER BY s.ts;

SELECT t.name, st.state, st.io_wait, ROUND(SUM(st.dur)/1e6,2) AS ms
FROM thread_state st JOIN thread t USING(utid) JOIN process p USING(upid)
WHERE p.name = 'com.mitun.sonora' AND st.dur > 0 AND st.state = 'D'
GROUP BY t.utid, st.state, st.io_wait ORDER BY ms DESC;
