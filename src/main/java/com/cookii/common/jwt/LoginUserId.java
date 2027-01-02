package com.cookii.common.jwt;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;

// Controller의 Long 파라미터에 현재 로그인한 회원의 ID를 넣는다
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Parameter(name = LoginUserIdArgumentResolver.USER_ID_HEADER, in = ParameterIn.HEADER, required = true,
		description = "현재 회원 ID (토큰 인증 완성 전 임시)")
public @interface LoginUserId {
}
