package com.zhevlakov.findjobtelegrambot.user;

import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    @Query("select u.isSearching from UserEntity u where u.userId = :userId")
    Boolean isSearching(@Param("userId") Long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
        update UserEntity u set u.isSearching = :searching
        where u.userId = :userId and u.isSearching <> :searching
        """)
    int updateSearching(@Param("userId") Long userId, @Param("searching") boolean searching);

    boolean existsByUserIdAndState(Long chatId, FsmStates state);

    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("""
        update UserEntity u
        set u.state = :state
        where u.userId = :chatId
    """)
    int updateState(
            @Param("chatId") Long chatId,
            @Param("state") FsmStates state);

    @Query("""
        select u.userId from UserEntity u
            where u.isSearching = :is_searching
                and u.userId > :last_user_id
            order by u.userId asc
    """)
    Slice<Long> findUsersBySearchingParam(
            @Param("is_searching") Boolean isSearching,
            @Param("last_user_id") Long lastUserId,
            Pageable pageable
    );
}
