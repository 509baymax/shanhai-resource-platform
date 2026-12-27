package com.etoak.business;

import com.etoak.system.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;
import java.util.*;

import static com.etoak.business.BusinessController.PostForm;

@Repository
@RequiredArgsConstructor
public class BusinessRepository {
    private final JdbcTemplate db;

    private int insert(String sql, Object... args) {
        var keys = new GeneratedKeyHolder();
        db.update(connection -> {
            var ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).intValue();
    }

    public List<Map<String, Object>> posts() {
        return db.queryForList("""
            SELECT p.id,p.type,p.title,p.category,p.region,p.description,p.keywords,p.quantity,
                   p.image,p.owner_id AS ownerId,u.realname AS ownerName,
                   DATE_FORMAT(p.created_at,'%Y-%m-%d %H:%i') AS createdAt,p.status
            FROM post p JOIN `user` u ON u.id=p.owner_id
            WHERE u.status=1
            ORDER BY p.created_at DESC, p.id DESC
            """);
    }

    record LockedPost(int owner, String type, String title, String status, boolean enabled) {}
    public LockedPost lockPost(int id) {
        var rows = db.query("""
            SELECT p.owner_id,p.type,p.title,p.status,u.status FROM post p
            JOIN `user` u ON u.id=p.owner_id WHERE p.id=? FOR UPDATE
            """, (rs, n) -> new LockedPost(rs.getInt(1), rs.getString(2), rs.getString(3),
                                          rs.getString(4), rs.getBoolean(5)), id);
        if (rows.isEmpty()) throw new IllegalArgumentException("该信息不存在或已删除");
        return rows.get(0);
    }

    public int addPost(int owner, PostForm p) {
        return insert("""
            INSERT INTO post(owner_id,type,category,title,region,quantity,keywords,description,image,status)
            VALUES(?,?,?,?,?,?,?,?,?,?)
            """, owner,p.type(),p.category(),p.title(),p.region(),p.quantity(),p.keywords(),
            p.description(),p.image(),p.status());
    }

    public void editPost(int id, PostForm p) {
        db.update("""
            UPDATE post SET category=?,title=?,region=?,quantity=?,keywords=?,description=?,
                            image=?,status=? WHERE id=?
            """, p.category(),p.title(),p.region(),p.quantity(),p.keywords(),
            p.description(),p.image(),p.status(),id);
    }

    public void deletePost(int id) {
        Integer count = db.queryForObject("SELECT COUNT(*) FROM cooperation WHERE supply_id=? OR demand_id=?",
                Integer.class, id, id);
        if (count != null && count > 0)
            throw new IllegalArgumentException("已有合作记录，请改为关闭以保留双方的历史信息");
        db.update("DELETE FROM post WHERE id=?", id);
    }

    public int addApplication(int supply, int demand, int from, int to, String note) {
        return insert("""
            INSERT INTO cooperation(supply_id,demand_id,applicant_id,receiver_id,note)
            VALUES(?,?,?,?,?)
            """, supply,demand,from,to,note);
    }

    record LockedApplication(int from, int to, String status, String title) {}
    public LockedApplication lockApplication(int id) {
        var rows = db.query("""
            SELECT c.applicant_id,c.receiver_id,c.status,p.title FROM cooperation c
            JOIN post p ON p.id=c.supply_id WHERE c.id=? FOR UPDATE
            """, (rs,n) -> new LockedApplication(rs.getInt(1), rs.getInt(2),
                                                 rs.getString(3), rs.getString(4)), id);
        if (rows.isEmpty()) throw new IllegalArgumentException("合作申请不存在");
        return rows.get(0);
    }

    public void changeStatus(int id, String status) {
        db.update("UPDATE cooperation SET status=? WHERE id=?", status, id);
    }

    public void recordEvent(int id, int author, int recipient, String content, String title) {
        db.update("INSERT INTO cooperation_progress(cooperation_id,author_id,content) VALUES(?,?,?)",
                id,author,content);
        db.update("INSERT INTO sys_message(cooperation_id,user_id,content) VALUES(?,?,?)",
                id,recipient,"《" + title + "》" + content);
    }

    /** 仅查询本人参与的项目及其进度，管理员可查看全局。两次批量查询避免按项目循环访问数据库。 */
    public List<Map<String, Object>> cooperations(User actor) {
        boolean admin = actor.getRole() == 1;
        String scope = admin ? "" : " WHERE c.applicant_id=? OR c.receiver_id=?";
        Object[] args = admin ? new Object[0] : new Object[]{actor.getId(),actor.getId()};
        var rows = db.queryForList("""
            SELECT c.id,c.supply_id AS supplyId,c.demand_id AS demandId,s.title AS supplyTitle,
                   d.title AS demandTitle,su.realname AS supplierName,du.realname AS demanderName,
                   c.applicant_id AS applicantId,c.receiver_id AS receiverId,c.status,
                   DATE_FORMAT(c.created_at,'%Y-%m-%d %H:%i') AS createdAt,c.note
            FROM cooperation c JOIN post s ON s.id=c.supply_id JOIN post d ON d.id=c.demand_id
            JOIN `user` su ON su.id=s.owner_id JOIN `user` du ON du.id=d.owner_id
            """ + scope + " ORDER BY c.created_at DESC,c.id DESC", args);
        var events = db.queryForList("""
            SELECT h.cooperation_id AS cid,h.content,u.realname AS authorName,
                   DATE_FORMAT(h.created_at,'%Y-%m-%d %H:%i') AS createdAt
            FROM cooperation_progress h JOIN cooperation c ON c.id=h.cooperation_id
            JOIN `user` u ON u.id=h.author_id
            """ + scope + " ORDER BY h.created_at,h.id",args);
        Map<Object,List<Map<String,Object>>> timeline = new HashMap<>();
        for (var event : events)
            timeline.computeIfAbsent(event.remove("cid"), k -> new ArrayList<>()).add(event);
        for (var row : rows)
            row.put("progress", timeline.getOrDefault(row.get("id"), List.of()));
        return rows;
    }

    public List<Map<String,Object>> messages(int userId) {
        var rows = db.queryForList("""
            SELECT id,content,DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createdAt,
                   is_read AS isRead,cooperation_id AS cooperationId
            FROM sys_message WHERE user_id=? ORDER BY created_at DESC,id DESC
            """,userId);
        for (var row : rows) {
            var flag = row.get("isRead");
            row.put("isRead", Boolean.TRUE.equals(flag) || "1".equals(String.valueOf(flag)));
        }
        return rows;
    }

    public void read(int userId, Integer id) {
        if (id == null) db.update("UPDATE sys_message SET is_read=1 WHERE user_id=?",userId);
        else db.update("UPDATE sys_message SET is_read=1 WHERE user_id=? AND id=?",userId,id);
    }

    public Map<String,Object> stats() {
        var totals = db.queryForMap("""
            SELECT COUNT(CASE WHEN type='SUPPLY' THEN 1 END) AS supplyCount,
                   COUNT(CASE WHEN type='DEMAND' THEN 1 END) AS demandCount,
                   (SELECT COUNT(*) FROM cooperation) AS cooperationCount,
                   (SELECT COUNT(*) FROM cooperation WHERE status='COMPLETED') AS completedCount,
                   (SELECT COUNT(*) FROM `user` WHERE status=1) AS userCount
            FROM post p JOIN `user` u ON p.owner_id=u.id WHERE u.status=1
            """);
        totals.put("trend", db.queryForList("""
            WITH RECURSIVE days(d) AS (
                SELECT CURRENT_DATE - INTERVAL 6 DAY
                UNION ALL SELECT d + INTERVAL 1 DAY FROM days WHERE d < CURRENT_DATE
            )
            SELECT DATE_FORMAT(days.d,'%m-%d') AS date,
                   COUNT(CASE WHEN p.type='SUPPLY' THEN 1 END) AS supply,
                   COUNT(CASE WHEN p.type='DEMAND' THEN 1 END) AS demand
            FROM days LEFT JOIN post p ON p.created_at >= days.d AND p.created_at < days.d + INTERVAL 1 DAY
                AND p.owner_id IN (SELECT id FROM `user` WHERE status=1)
            GROUP BY days.d ORDER BY days.d
            """));
        totals.put("categories", db.queryForList("""
            SELECT p.category AS name,COUNT(CASE WHEN type='SUPPLY' THEN 1 END) AS supply,
                   COUNT(CASE WHEN type='DEMAND' THEN 1 END) AS demand
            FROM post p JOIN `user` u ON p.owner_id=u.id WHERE u.status=1
            GROUP BY p.category ORDER BY COUNT(*) DESC,p.category
            """));
        return totals;
    }
}
