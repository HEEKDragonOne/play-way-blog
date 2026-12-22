package com.tothefor.core.validator;

import cn.hutool.core.util.ReUtil;
import cn.hutool.http.HtmlUtil;
import com.tothefor.core.annotation.Xss;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** 自定义 XSS 校验注解实现 */
public class XssValidator implements ConstraintValidator<Xss, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext constraintValidatorContext) {
        // 空值交由 @NotBlank 等注解处理，此处只判断非空内容是否含 HTML 标记
        if (value == null) {
            return true;
        }
        return !ReUtil.contains(HtmlUtil.RE_HTML_MARK, value);
    }

}
