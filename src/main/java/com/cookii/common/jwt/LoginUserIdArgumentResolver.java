package com.cookii.common.jwt;

import org.springframework.core.MethodParameter;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.cookii.common.exception.GeneralException;
import com.cookii.common.status.error.ErrorStatus;

import lombok.RequiredArgsConstructor;

// TODO: 액세스 토큰 인증이 완성되면 헤더 대신 인증된 회원 ID를 반환하도록 바꾼다
@Component
@RequiredArgsConstructor
public class LoginUserIdArgumentResolver implements HandlerMethodArgumentResolver {

	static final String USER_ID_HEADER = "X-User-Id";

	// 헤더는 누구나 꾸밀 수 있어 개발 환경에서만 믿는다
	private static final Profiles HEADER_ALLOWED_PROFILES = Profiles.of("(local | test) & !prod");

	private final Environment environment;

	// @LoginUserId가 붙은 Long 파라미터만 처리한다
	@Override
	public boolean supportsParameter(MethodParameter parameter) {
		return parameter.hasParameterAnnotation(LoginUserId.class)
				&& Long.class.equals(parameter.getParameterType());
	}

	// 헤더의 회원 ID를 반환한다. 운영 환경이거나 값이 올바르지 않으면 401이다
	@Override
	public Long resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
			NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
		String userId = webRequest.getHeader(USER_ID_HEADER);
		if (userId == null || !environment.acceptsProfiles(HEADER_ALLOWED_PROFILES)) {
			throw new GeneralException(ErrorStatus.UNAUTHORIZED);
		}
		try {
			return Long.valueOf(userId);
		} catch (NumberFormatException e) {
			throw new GeneralException(ErrorStatus.UNAUTHORIZED);
		}
	}
}
