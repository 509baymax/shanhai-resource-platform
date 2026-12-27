package com.etoak.business;

import com.etoak.system.entity.User;
import com.etoak.system.vo.ResultVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 会话用户由拦截器注入，客户端不能指定申请人或发布人。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class BusinessController {
    private final BusinessService service;
    private final BusinessRepository repo;

    public record PostForm(String type, String category, String title, String region,
                           String quantity, String keywords, String description,
                           String image, String status) {}
    public record Application(int supplyId, int demandId, String note) {}
    public record Decision(String action, String note) {}

    @GetMapping("/posts")
    public ResultVO<?> list() {
        return ResultVO.success(repo.posts());
    }

    @PostMapping("/posts")
    public ResultVO<?> create(@RequestAttribute("actor") User actor, @RequestBody PostForm form) {
        return ResultVO.success(service.create(actor, form));
    }

    @PutMapping("/posts/{id}")
    public ResultVO<?> edit(@RequestAttribute("actor") User actor, @PathVariable("id") int id,
                            @RequestBody PostForm form) {
        service.edit(actor, id, form);
        return ResultVO.success();
    }

    @DeleteMapping("/posts/{id}")
    public ResultVO<?> remove(@RequestAttribute("actor") User actor, @PathVariable("id") int id) {
        service.remove(actor, id);
        return ResultVO.success();
    }

    @GetMapping("/matches/{id}")
    public ResultVO<?> matches(@PathVariable("id") int id) {
        return ResultVO.success(service.matches(id));
    }

    @GetMapping("/cooperations")
    public ResultVO<?> cooperations(@RequestAttribute("actor") User actor) {
        return ResultVO.success(repo.cooperations(actor));
    }

    @PostMapping("/cooperations")
    public ResultVO<?> apply(@RequestAttribute("actor") User actor, @RequestBody Application form) {
        return ResultVO.success(service.apply(actor, form));
    }

    @PostMapping("/cooperations/{id}/action")
    public ResultVO<?> act(@RequestAttribute("actor") User actor, @PathVariable("id") int id,
                           @RequestBody Decision decision) {
        service.act(actor, id, decision);
        return ResultVO.success();
    }

    @GetMapping("/messages")
    public ResultVO<?> messages(@RequestAttribute("actor") User actor) {
        return ResultVO.success(repo.messages(actor.getId()));
    }

    @PutMapping("/messages/{id}/read")
    public ResultVO<?> read(@RequestAttribute("actor") User actor, @PathVariable("id") int id) {
        repo.read(actor.getId(), id);
        return ResultVO.success();
    }

    @PutMapping("/messages/read")
    public ResultVO<?> readAll(@RequestAttribute("actor") User actor) {
        repo.read(actor.getId(), null);
        return ResultVO.success();
    }

    @GetMapping("/stats")
    public ResultVO<?> stats() {
        return ResultVO.success(repo.stats());
    }
}
