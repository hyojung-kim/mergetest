package com.team.cafe.config_js;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {

    // 400 계열: 잘못된 요청/상태
    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public Object handleBadRequest(Exception ex, RedirectAttributes ra, HttpServletRequest req) throws Exception {
        if (shouldBypass(req, ex)) throw ex; // 정적/404 등은 건드리지 않음
        if (isAjax(req)) return ResponseEntity.badRequest().body(nonEmpty(ex.getMessage(), "요청을 처리할 수 없습니다."));
        ra.addFlashAttribute("error", nonEmpty(ex.getMessage(), "요청을 처리할 수 없습니다."));
        return "redirect:" + getSafeReferer(req);
    }

    // 403 계열: 권한 문제
    @ExceptionHandler(SecurityException.class)
    public Object handleSecurity(SecurityException ex, RedirectAttributes ra, HttpServletRequest req) throws Exception {
        if (shouldBypass(req, ex)) throw ex;
        if (isAjax(req)) return ResponseEntity.status(403).body(nonEmpty(ex.getMessage(), "권한이 없습니다."));
        ra.addFlashAttribute("error", nonEmpty(ex.getMessage(), "권한이 없습니다."));
        return "redirect:" + getSafeReferer(req);
    }

    // (선택) 알 수 없는 오류 - 범위를 좁혀 유지하려면 두세요. 넓히고 싶지 않다면 이 메서드는 삭제해도 됨.
    @ExceptionHandler(Exception.class)
    public Object handleUnknown(Exception ex, RedirectAttributes ra, HttpServletRequest req) throws Exception {
        if (shouldBypass(req, ex)) throw ex;
        if (isAjax(req)) return ResponseEntity.internalServerError().body("알 수 없는 오류가 발생했습니다.");
        ra.addFlashAttribute("error", "알 수 없는 오류가 발생했습니다.");
        return "redirect:" + getSafeReferer(req);
    }

    /* ---------- helpers ---------- */

    /** 정적 리소스/파비콘/확장자 있는 파일 OR 404 계열 예외는 전역 처리에서 제외 */
    private boolean shouldBypass(HttpServletRequest req, Exception ex) {
        return isStatic(req) || isNotFound(ex);
    }

    /** 정적 자원 요청 판단 */
    private boolean isStatic(HttpServletRequest req) {
        String u = req.getRequestURI();
        if (u == null) return false;
        if (u.equals("/favicon.ico")) return true;
        if (u.startsWith("/css/") || u.startsWith("/js/") || u.startsWith("/images/")
                || u.startsWith("/webjars/") || u.startsWith("/static/")) return true;
        // 확장자(.css/.js/.png 등)가 있으면 정적 취급
        return u.contains(".");
    }

    /** 404 류 예외는 그대로 Spring에게 맡김 */
    private boolean isNotFound(Exception ex) {
        return (ex instanceof NoHandlerFoundException) || (ex instanceof NoResourceFoundException);
    }

    /** AJAX / fetch 요청 여부 판단 */
    private boolean isAjax(HttpServletRequest req) {
        String xr = req.getHeader("X-Requested-With");
        String accept = req.getHeader("Accept");
        return "XMLHttpRequest".equalsIgnoreCase(xr)
                || (accept != null && accept.contains("application/json"));
    }

    private String nonEmpty(String s, String fallback) {
        return (s == null || s.isBlank()) ? fallback : s;
    }

    /** Referer 없으면 홈("/") */
    private String getSafeReferer(HttpServletRequest req) {
        String ref = req.getHeader("Referer");
        return (ref == null || ref.isBlank()) ? "/" : ref;
    }
}