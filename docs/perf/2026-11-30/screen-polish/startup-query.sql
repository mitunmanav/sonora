SELECT p.pid, p.name, t.tid, t.name AS thread, ROUND(SUM(s.dur)/1e6, 2) AS cpu_ms
FROM sched s JOIN thread t USING(utid) JOIN process p USING(upid)
WHERE p.name = 'com.mitun.sonora' AND s.dur > 0
GROUP BY t.utid ORDER BY cpu_ms DESC;

SELECT t.name AS thread, s.name, ROUND(s.dur/1e6, 2) AS ms
FROM slice s JOIN thread_track tt ON s.track_id = tt.id
JOIN thread t USING(utid) JOIN process p USING(upid)
WHERE p.name = 'com.mitun.sonora' AND s.dur > 10000000
ORDER BY s.dur DESC LIMIT 30;

SELECT t.name, st.state, st.io_wait, ROUND(SUM(st.dur)/1e6,2) AS ms
FROM thread_state st JOIN thread t USING(utid) JOIN process p USING(upid)
WHERE p.name = 'com.mitun.sonora' AND st.dur > 0
GROUP BY t.utid, st.state, st.io_wait ORDER BY ms DESC LIMIT 30;
