package com.tothefor.captcha.util;

import cn.hutool.captcha.generator.CodeGenerator;
import cn.hutool.core.math.Calculator;
import cn.hutool.core.util.CharUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;

import java.io.Serial;

/** 无符号计算验证码生成器 */
public class UnsignedMathGenerator implements CodeGenerator {

    @Serial
    private static final long serialVersionUID = -5514819971774091076L;

    private static final String OPERATORS = "+-*";

    /** 参与计算数字最大位数 */
    private final int numberLength;

    public UnsignedMathGenerator() {
        this(2);
    }

    public UnsignedMathGenerator(int numberLength) {
        this.numberLength = numberLength;
    }

    @Override
    public String generate() {
        final int limit = getLimit();
        int a = RandomUtil.randomInt(limit);
        int b = RandomUtil.randomInt(limit);
        String max = Integer.toString(Math.max(a, b));
        String min = Integer.toString(Math.min(a, b));
        max = StrUtil.padPre(max, numberLength, CharUtil.SPACE);
        min = StrUtil.padPre(min, numberLength, CharUtil.SPACE);
        return max + RandomUtil.randomChar(OPERATORS) + min + '=';
    }

    @Override
    public boolean verify(String code, String userInputCode) {
        int result;
        try {
            result = Integer.parseInt(userInputCode);
        } catch (NumberFormatException e) {
            return false;
        }
        final int calculateResult = (int) Calculator.conversion(code);
        return result == calculateResult;
    }

    /** 验证码长度 */
    public int getLength() {
        return numberLength * 2 + 2;
    }

    /** 参与计算数字最大值 */
    private int getLimit() {
        return Integer.parseInt("1" + StrUtil.repeat('0', numberLength));
    }
}
