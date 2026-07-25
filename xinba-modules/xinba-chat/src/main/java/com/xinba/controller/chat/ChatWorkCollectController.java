package com.xinba.controller.chat;

import lombok.RequiredArgsConstructor;
import com.xinba.service.chat.IChatWorkCollectService;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import com.xinba.common.core.validate.AddGroup;
import com.xinba.common.web.core.BaseController;
import com.xinba.common.core.domain.R;
import com.xinba.domain.bo.chat.ChatWorkCollectBo;
import com.xinba.domain.vo.chat.ChatWorkCollectVo;

import java.util.List;

/**
 * 作品收藏（小程序用户收藏热门作品 / 生成图）
 *
 * @author xinba
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/workCollect")
public class ChatWorkCollectController extends BaseController {

    private final IChatWorkCollectService workCollectService;

    /**
     * 收藏
     */
    @PostMapping("/add")
    public R<Void> add(@Validated(AddGroup.class) @RequestBody ChatWorkCollectBo bo) {
        return toAjax(workCollectService.collect(bo));
    }

    /**
     * 取消收藏
     */
    @PostMapping("/cancel")
    public R<Void> cancel(@Validated(AddGroup.class) @RequestBody ChatWorkCollectBo bo) {
        return toAjax(workCollectService.cancel(bo));
    }

    /**
     * 我的收藏列表（按 work_type 补全作品信息）
     */
    @GetMapping("/list")
    public R<List<ChatWorkCollectVo>> list() {
        return R.ok(workCollectService.listMine());
    }

    /**
     * 检查某作品是否已收藏
     */
    @GetMapping("/check")
    public R<Boolean> check(@RequestParam String workId, @RequestParam String workType) {
        return R.ok(workCollectService.check(workId, workType));
    }
}
