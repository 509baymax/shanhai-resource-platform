package com.etoak.business;

import com.etoak.business.BusinessController.*;
import com.etoak.business.BusinessRepository.LockedPost;
import com.etoak.system.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BusinessService {
    private final BusinessRepository repo;
    private static final List<String> CATEGORIES = List.of("农业","教育","医疗","技术","文旅","人才");

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }

    private static String text(String raw, String label, int limit, boolean required) {
        String value = raw == null ? "" : raw.strip();
        require(!required || !value.isEmpty(), "请填写" + label);
        require(value.length() <= limit, label + "不能超过" + limit + "字");
        return value;
    }

    private static PostForm validate(PostForm form) {
        require("SUPPLY".equals(form.type()) || "DEMAND".equals(form.type()), "信息类型不正确");
        require(form.category() != null && CATEGORIES.contains(form.category()), "请选择有效类别");
        String status = form.status() == null ? "OPEN" : form.status();
        require("OPEN".equals(status) || "CLOSED".equals(status), "信息状态不正确");
        String image = text(form.image(), "图片地址", 300, false);
        require(image.isEmpty() || image.matches("/api/images/[0-9a-f-]{36}[.](png|jpg)"),
                "请使用系统上传的图片");
        String keywords = text(form.keywords(), "关键词", 120, true);
        require(!tokens(keywords).isEmpty(), "请提供有效关键词");
        return new PostForm(form.type(), form.category(), text(form.title(),"标题",80,true),
                text(form.region(),"地区",40,true), text(form.quantity(),"数量",50,true),
                keywords,text(form.description(),"说明",1500,true),image,status);
    }

    private static boolean canPublish(User actor, String type) {
        return (actor.getRole() == 2 && "SUPPLY".equals(type))
                || (actor.getRole() == 3 && "DEMAND".equals(type));
    }

    @Transactional
    public int create(User actor, PostForm form) {
        var post = validate(form);
        require(canPublish(actor, post.type()), "当前账号无法发布该类型的信息");
        return repo.addPost(actor.getId(), post);
    }

    private LockedPost editable(User actor, int id) {
        var row = repo.lockPost(id);
        require(actor.getRole() == 1 || (row.owner() == actor.getId() && canPublish(actor, row.type())),
                "仅限发布人或管理员操作");
        return row;
    }

    @Transactional
    public void edit(User actor, int id, PostForm form) {
        var old = editable(actor, id);
        require(old.type().equals(form.type()), "不允许变更供需类型");
        repo.editPost(id, validate(form));
    }

    @Transactional
    public void remove(User actor, int id) {
        editable(actor, id);
        repo.deletePost(id);
    }

    private static Set<String> tokens(String words) {
        return Arrays.stream(words.toLowerCase(Locale.ROOT).split("[,，、;；\\s\\p{Z}]+"))
                .filter(s -> !s.isBlank()).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** 分母始终是需求侧关键词数；从供给或需求入口查看同一对信息，得分一致。 */
    public List<Map<String,Object>> matches(int id) {
        var all = repo.posts();
        var source = all.stream().filter(p -> p.get("id").equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("该信息不存在或已停用"));
        List<Map<String,Object>> results = new ArrayList<>();
        if (!"OPEN".equals(source.get("status"))) return results;
        for (var target : all) {
            if (source.get("type").equals(target.get("type")) || !"OPEN".equals(target.get("status"))
                    || source.get("ownerId").equals(target.get("ownerId"))) continue;
            boolean isSupply = "SUPPLY".equals(source.get("type"));
            var supply = isSupply ? source : target;
            var demand = isSupply ? target : source;
            var wanted = tokens((String) demand.get("keywords"));
            var hits = tokens((String) supply.get("keywords"));
            hits.retainAll(wanted);
            boolean sameClass = source.get("category").equals(target.get("category"));
            if (!sameClass && hits.isEmpty()) continue;
            boolean sameRegion = source.get("region").equals(target.get("region"));
            int points = Math.round(30f * hits.size() / Math.max(1,wanted.size()));
            int score = (sameClass ? 50 : 0) + points + (sameRegion ? 20 : 0);
            var reasons = new ArrayList<String>();
            if (sameClass) reasons.add("同类 +50");
            if (!hits.isEmpty()) reasons.add("命中" + String.join("、", hits) + " +" + points);
            if (sameRegion) reasons.add("地区相同 +20");
            target.put("score",score);
            target.put("reason",String.join(" · ", reasons));
            results.add(target);
        }
        results.sort(Comparator.<Map<String,Object>>comparingInt(p -> (int)p.get("score")).reversed());
        return results;
    }

    @Transactional
    public int apply(User actor, Application form) {
        require(form.supplyId() > 0 && form.demandId() > 0 && form.supplyId() != form.demandId(),
                "请选择有效的资源和需求");
        // 固定顺序加锁，避免两方同时提交造成重复对接。
        var supply = repo.lockPost(form.supplyId());
        var demand = repo.lockPost(form.demandId());
        require("SUPPLY".equals(supply.type()) && "DEMAND".equals(demand.type()), "供需类型不符");
        require(supply.enabled() && demand.enabled()
                && "OPEN".equals(supply.status()) && "OPEN".equals(demand.status()), "供需信息已关闭或停用");
        int from = actor.getId();
        require(supply.owner() != demand.owner() &&
                ((from == supply.owner() && actor.getRole() == 2)
                || (from == demand.owner() && actor.getRole() == 3)), "请使用自己发布的资源或需求申请合作");
        int to = from == supply.owner() ? demand.owner() : supply.owner();
        String note = text(form.note(), "申请说明", 500,false);
        int id;
        try {
            id = repo.addApplication(form.supplyId(),form.demandId(),from,to,note);
        } catch (DuplicateKeyException ex) {
            throw new IllegalArgumentException("双方已有待审批或进行中的合作，请勿重复申请");
        }
        repo.recordEvent(id,from,to, "发起申请" + (note.isEmpty() ? "" : "：" + note),supply.title());
        return id;
    }

    /** 状态、进度与对方的站内消息在同一事务内提交。 */
    @Transactional
    public void act(User actor, int id, Decision form) {
        var row = repo.lockApplication(id);
        int user = actor.getId();
        require(actor.getRole() != 1 && (row.from()==user || row.to()==user), "仅限合作双方操作");
        String action = form.action();
        String note = text(form.note(), "操作说明", 500, "PROGRESS".equals(action) || "COMMENT".equals(action));
        String event;
        if ("COMMENT".equals(action)) {
            require("PENDING".equals(row.status()) || "ACCEPTED".equals(row.status()), "该合作已经结束");
            event = "沟通记录：" + note;
        } else if ("ACCEPT".equals(action) || "REJECT".equals(action)) {
            require(user == row.to(), "仅接收方可以审批申请");
            require("PENDING".equals(row.status()), "申请已处理，请刷新列表");
            boolean accept = "ACCEPT".equals(action);
            repo.changeStatus(id, accept ? "ACCEPTED" : "REJECTED");
            event = accept ? "同意申请" : "拒绝申请";
        } else if ("PROGRESS".equals(action) || "COMPLETE".equals(action)) {
            require("ACCEPTED".equals(row.status()), "仅进行中的合作可更新");
            boolean done = "COMPLETE".equals(action);
            if (done) repo.changeStatus(id,"COMPLETED");
            event = done ? "完成合作" : "更新进度";
        } else {
            throw new IllegalArgumentException("未知操作");
        }
        int recipient = user == row.to() ? row.from() : row.to();
        repo.recordEvent(id,user,recipient,event + (note.isEmpty() ? "" : "：" + note),row.title());
    }
}
