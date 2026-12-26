package com.zhevlakov.findjobtelegrambot.user;

import com.zhevlakov.findjobtelegrambot.fsm.FsmStates;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(
            UserRepository userRepository
    ) {
        this.userRepository = userRepository;
    }

    public UserEntity createNewUser(Long chatId, String userTag) {
        if (userRepository.existsById(chatId)) {
            return getUserById(chatId);
        }

        UserEntity newUser = new UserEntity(chatId, userTag, FsmStates.FREE, null);
        return userRepository.save(newUser);
    }

    public UserEntity getUserById(Long chatId) {
        return userRepository.findById(chatId)
                .orElseThrow(() -> new EntityNotFoundException("Нет элемента с chatId=" + chatId));
    }

    public boolean isSearching(Long userId) {
        return Boolean.TRUE.equals(userRepository.isSearching(userId));
    }

    @Transactional
    public UserSearchStatus startSearching(Long userId) {
        var user = getUserById(userId);
        if (user.getState().isEditingQuery()) {
            return UserSearchStatus.EDITING_QUERY;
        }
        if (user.getState() == FsmStates.WATCH_FAVOURITE) {
            user.setState(FsmStates.FREE);
        }
        var query = user.getUserQuery();
        if (query == null || !query.hasPosition()) {
            return UserSearchStatus.NO_QUERY;
        }
        return userRepository.updateSearching(userId, true) > 0
                ? UserSearchStatus.STARTED : UserSearchStatus.ALREADY_SEARCHING;
    }

    public UserSearchStatus getSearchStatus(Long userId) {
        var user = getUserById(userId);
        if (user.getState().isEditingQuery()) {
            return UserSearchStatus.EDITING_QUERY;
        }
        var query = user.getUserQuery();
        if (query == null || !query.hasPosition()) {
            return UserSearchStatus.NO_QUERY;
        }

        return user.getSearching() ? UserSearchStatus.ALREADY_SEARCHING : UserSearchStatus.NOT_SEARCHING;
    }

    public boolean stopSearching(Long userId) {
        return userRepository.updateSearching(userId, false) > 0;
    }

    public boolean haveUser(Long chatId) {
        return userRepository.existsById(chatId);
    }

    public boolean isUserFree(Long chatId) {
        return userRepository.existsByUserIdAndState(chatId, FsmStates.FREE);
    }

    public UserEntity updateUser(UserEntity user) {
        return userRepository.save(user);
    }

    public UserEntity changeUserState(UserEntity user, FsmStates nextState) {
        user.setState(nextState);
        return updateUser(user);
    }

    public boolean changeUserState(Long userId, FsmStates nextState) {
        return userRepository.updateState(userId, nextState) > 0;
    }

    public boolean hasState(Long chatId, FsmStates state) {
        return userRepository.existsByUserIdAndState(chatId, state);
    }

    public Slice<Long> findUserBySearchingParam(Boolean isSearching, Long lastUserId, Pageable pageable) {
        return userRepository.findUsersBySearchingParam(isSearching, lastUserId, pageable);
    }
}
