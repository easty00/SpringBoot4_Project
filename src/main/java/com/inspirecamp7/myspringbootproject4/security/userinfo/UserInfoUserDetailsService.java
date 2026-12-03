package com.inspirecamp7.myspringbootproject4.security.userinfo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserInfoUserDetailsService implements UserDetailsService {
    @Autowired
    private UserInfoRepository userInfoRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
//        Optional<UserInfo> optionalUserInfo = userInfoRepository.findByEmail(username);
//        Optional<UserInfoUserDetails> userInfoUserDetailsOptional =
//                optionalUserInfo.map(userInfoEntity -> new UserInfoUserDetails(userInfoEntity));
//        UserInfoUserDetails userDetails = userInfoUserDetailsOptional
//                .orElseThrow(() -> new UsernameNotFoundException("Security User Not Found " + username));
//        return userDetails;

        // 함수형으로 프로그래밍함
        return userInfoRepository.findByEmail(username)
                .map(UserInfoUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("Security User Not Found " + username));
    }

    public String addUser(UserInfo userInfo) {
        //password 인코딩하기
        userInfo.setPassword(passwordEncoder.encode(userInfo.getPassword()));
        UserInfo savedUserInfo = userInfoRepository.save(userInfo);
        return savedUserInfo.getEmail() + " user added!!";
    }
}