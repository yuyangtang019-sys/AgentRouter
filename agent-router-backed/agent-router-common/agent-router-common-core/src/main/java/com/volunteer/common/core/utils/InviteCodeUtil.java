package com.volunteer.common.core.utils;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 邀请码生成工具
 *
 * @author zhongzheng
 * @date 2025/03/25
 */
public class InviteCodeUtil {

    /**
     * 邀请码长度 8位
     */
    private static int CODE_DEFAULT_SIZE = 8;

    private final static String[] chars =
        new String[] {"a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m", "n", "o", "p", "q", "r", "s",
            "t", "u", "v", "w", "x", "y", "z", "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "A", "B", "C", "D",
            "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y",
            "Z"};

    /**
     * 随机生成8位字符
     *
     * @return
     */
    public static String randomStr(int length, List<String> blackList) {
        Random random = new Random();
        List<String> set = Arrays.stream(chars)
            .filter(t -> !blackList.contains(t))
            .collect(Collectors.toList());
        return IntStream.range(0, length)
            .mapToObj(t -> set.get(random.nextInt(set.size())))
            .collect(Collectors.joining());

    }

    /**
     * 随机生成8位字符
     *
     * @return
     */
    public static String randomStr(List<String> blackList) {
        return randomStr(CODE_DEFAULT_SIZE, blackList);
    }
}
