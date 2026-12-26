alter table vacancy
add constraint unique_vacancy_url UNIQUE(url);

alter table user_vacancy
add constraint unique_user_id_vacancy_id UNIQUE(user_id, vacancy_id);