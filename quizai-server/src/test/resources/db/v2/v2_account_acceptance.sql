-- Run only within the runner's rollback-only TEST transaction.
DO $$
DECLARE a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); fixture_phone text;
BEGIN
 IF current_database()<>'quizai_v2_test' THEN RAISE EXCEPTION 'TEST only'; END IF;
 INSERT INTO users(id,email_normalized,password_hash,display_name,role)
 VALUES(a,a::text||'@fixture.invalid',repeat('x',60),'','STUDENT');
 IF NOT EXISTS(SELECT 1 FROM users WHERE id=a AND username_normalized IS NULL AND phone_normalized IS NULL AND updated_at IS NOT NULL) THEN RAISE EXCEPTION 'Legacy compatibility failed'; END IF;
 LOOP
  fixture_phone := '+849'||lpad(floor(random()*100000000)::bigint::text,8,'0');
  EXIT WHEN NOT EXISTS(SELECT 1 FROM users WHERE phone_normalized=fixture_phone);
 END LOOP;
 UPDATE users SET username_normalized='fixture.'||replace(a::text,'-','')::varchar(20),phone_normalized=fixture_phone WHERE id=a;
 BEGIN
  INSERT INTO users(id,email_normalized,password_hash,role,username_normalized)
   SELECT b,b::text||'@fixture.invalid',repeat('x',60),'TEACHER',username_normalized FROM users WHERE id=a;
  RAISE EXCEPTION 'Duplicate username accepted';
 EXCEPTION WHEN unique_violation THEN NULL; END;
 BEGIN
  UPDATE users SET username_normalized='UPPERCASE' WHERE id=a;
  RAISE EXCEPTION 'Unnormalized username accepted';
 EXCEPTION WHEN check_violation THEN NULL; END;
 BEGIN
  UPDATE users SET phone_normalized='0912345678' WHERE id=a;
  RAISE EXCEPTION 'Unnormalized phone accepted';
 EXCEPTION WHEN check_violation THEN NULL; END;
 BEGIN
  INSERT INTO users(id,email_normalized,password_hash,role,phone_normalized)
   VALUES(b,b::text||'@fixture.invalid',repeat('x',60),'STUDENT',fixture_phone);
  RAISE EXCEPTION 'Duplicate phone accepted';
 EXCEPTION WHEN unique_violation THEN NULL; END;
 BEGIN
  INSERT INTO users(email_normalized,password_hash,role)
   SELECT email_normalized,repeat('x',60),'STUDENT' FROM users WHERE id=a;
  RAISE EXCEPTION 'Duplicate email accepted';
 EXCEPTION WHEN unique_violation THEN NULL; END;
END $$;
