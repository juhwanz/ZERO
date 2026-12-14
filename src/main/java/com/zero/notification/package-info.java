/**
 * 알림: 아웃박스 이벤트 저장·발행. payment가 발행한 이벤트 타입만 참조한다.
 */
@ApplicationModule(allowedDependencies = {"payment", "common"})
package com.zero.notification;

import org.springframework.modulith.ApplicationModule;
