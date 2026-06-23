package org.sgt.ai.backend.smartfinance.codegroupteste.repository;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<Member, Long> {
}
