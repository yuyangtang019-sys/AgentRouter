package com.volunteer.system.controller.system;

import lombok.RequiredArgsConstructor;
import com.volunteer.common.core.domain.R;
import com.volunteer.common.satoken.utils.LoginHelper;
import com.volunteer.common.web.core.BaseController;
import com.volunteer.system.domain.vo.SysSocialVo;
import com.volunteer.system.service.ISysSocialService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 社会化关系
 *
 * @author zhongzheng
 * @date 2023-06-16
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/system/social")
public class SysSocialController extends BaseController {

    private final ISysSocialService socialUserService;

    /**
     * 查询社会化关系列表
     */
    @GetMapping("/list")
    public R<List<SysSocialVo>> list() {
        return R.ok(socialUserService.queryListByUserId(LoginHelper.getUserId()));
    }

}
