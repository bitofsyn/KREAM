package com.project.kream.Repository;

import org.springframework.data.jpa.repository.Query;
import com.project.kream.Model.Entity.ReplyLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

public interface ReplyLikeRepository extends JpaRepository<ReplyLike, Long> {
    boolean existsByCustomerIdAndStyleReplyId(Long customerId, Long replyId);

    @Modifying
    @Transactional
    void deleteByCustomerIdAndStyleReplyId(Long customerId, Long replyId);

    @Modifying
    @Transactional
    @Query("delete from ReplyLike r where r.styleReply.id in (select s.id from StyleReply s where s.id = ?1 or s.parentId = ?1)")
    void deleteAllByReplyOrParentId(Long replyId);
}
