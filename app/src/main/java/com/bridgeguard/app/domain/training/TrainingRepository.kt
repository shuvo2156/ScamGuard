package com.bridgeguard.app.domain.training

import com.bridgeguard.app.domain.model.EmergencyContact
import com.bridgeguard.app.domain.model.ScamCategory

object TrainingRepository {

    val scenarios: List<ScamScenarioFlashcard> = listOf(
        ScamScenarioFlashcard(
            id = "SCENARIO_BANK_CARD",
            category = ScamCategory.ILLEGAL_PART_TIME_JOB,
            titleEn = "The 'High-Pay Simple Part-Time' Bank Card Rental Trap",
            titleKo = "고액 일당 보장 '체크카드·통장 대여' 아르바이트 함정",
            targetVictimEn = "International students facing tuition or living expense pressures.",
            targetVictimKo = "등록금이나 생활비 마련이 급한 외국인 유학생 및 어학연수생.",
            simulatedMessage = "[외국인 유학생 특별 우대] 비자 무관 일당 100만원 당일 즉시 지급! 세금 감면용 미사용 통장/체크카드 3일간 대여해 주실 분 구합니다. 퀵서비스 착불 수령 가능. 텔레그램 @kr_job_quick 문의",
            sourceChannel = "Everytime / Facebook Foreigner Groups / Telegram",
            scamMechanismEn = "Scammers claim they need accounts for 'tax reduction' or 'shopping mall settlements'. In reality, your account is used as a mule account (대포통장) to receive stolen voice phishing money. Once detected, all your bank accounts in Korea are frozen immediately.",
            scamMechanismKo = "사기범들은 '절세'나 '쇼핑몰 결제 한도' 핑계를 대며 카드를 요구합니다. 실제로는 보이스피싱 피해자의 돈을 세탁하는 대포통장으로 사용되며, 적발 즉시 본인 명의의 모든 한국 은행 계좌가 거래 정지됩니다.",
            redFlagsEn = listOf(
                "Paying 500,000 ~ 1,500,000 KRW daily just for lending a card or account",
                "Asking to send the physical card via quick service (퀵서비스) or subway locker",
                "Requesting your bank PIN or internet banking security card",
                "Communicating strictly through encrypted apps like Telegram or WeChat"
            ),
            redFlagsKo = listOf(
                "카드나 통장만 빌려주는데 일당 50~150만원을 준다는 비상식적 고수익",
                "퀵서비스 기사나 지하철 물품보관함을 통해 실물 카드를 넘기라고 요구",
                "카드 비밀번호나 OTP, 보안카드 사진을 요구",
                "텔레그램이나 위챗 등 추적 회피 메신저로만 대화 유도"
            ),
            koreanLegalRisksEn = "Under Article 6 & Article 49 of the Electronic Financial Transactions Act, transferring or lending financial access media (cards, accounts, OTPs) is punishable by up to 5 YEARS IN PRISON or up to 30 MILLION KRW in fines. Foreigners face mandatory deportation (강제퇴거) and an entry ban of up to 10 years, even if they claimed they didn't know it was illegal.",
            koreanLegalRisksKo = "전자금융거래법 제6조 위반으로 5년 이하의 징역 또는 3천만원 이하의 벌금에 처해집니다. '사기인 줄 몰랐다'고 주장해도 처벌을 피할 수 없으며, 출입국관리법상 강제퇴거 및 최장 10년 입국금지 처분을 받게 됩니다. 또한 피해자에 대한 민사상 손해배상 책임까지 지게 됩니다.",
            preventiveRulesEn = listOf(
                "NEVER give your bank card, account number, or PIN to anyone under any circumstances.",
                "Legitimate Korean part-time jobs (알바) must follow immigration part-time work permit rules (시간제취업 허가).",
                "No legal company rents bank cards from university students."
            ),
            preventiveRulesKo = listOf(
                "어떠한 경우에도 본인의 통장, 체크카드, 비밀번호를 타인에게 양도·대여하지 마십시오.",
                "외국인 유학생 아르바이트는 반드시 출입국관리사무소의 '시간제취업 허가'를 받아야 합니다.",
                "학생의 개인 통장을 빌려서 사업하는 합법적 기업은 절대 존재하지 않습니다."
            ),
            helpline = EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE
        ),

        ScamScenarioFlashcard(
            id = "SCENARIO_CASH_COURIER",
            category = ScamCategory.ILLEGAL_PART_TIME_JOB,
            titleEn = "The 'Cash Collection & Delivery' Courier Accomplice Trap",
            titleKo = "부동산·채권 회수 위장 '현금 수거책' 심부름 알바",
            targetVictimEn = "International students looking for weekend or flexible part-time work.",
            targetVictimKo = "주말 단기 알바나 언어 능력이 부족해도 할 수 있는 일을 찾는 유학생.",
            simulatedMessage = "[단기 고수익 알바] 일당 30만원+교통비 전액 지원. 부동산 대금 또는 P2P 대출금 고객 현장 수납 대행. 서류 봉투 전달받아 지정 계좌로 무통장 입금만 해주시면 됩니다. 초보자/외국인 가능.",
            sourceChannel = "Job portal disguised ads / KakaoTalk Open Chat",
            scamMechanismEn = "The student is sent to meet actual voice phishing victims face-to-face, collect tens of millions in cash under the guise of 'legal debt collection', and deposit it into scammer accounts via ATM. The student is tracked by CCTV and arrested on site as a principal accomplice.",
            scamMechanismKo = "학생을 시켜 보이스피싱 피해자를 직접 만나 수천만원의 현금을 받게 한 뒤 무통장 송금하게 합니다. 사기 총책은 해외에 숨고, CCTV에 얼굴이 노출된 학생이 현장에서 사기죄 공범(현금 수거책)으로 즉시 긴급체포됩니다.",
            redFlagsEn = listOf(
                "Collecting large cash envelopes directly from strangers in street corners or cafes",
                "Using fake company names or fake digital business cards sent via KakaoTalk",
                "Dividing cash into 1 million KRW chunks to deposit via ATMs using different resident numbers",
                "Job interview conducted solely via mobile chat without visiting an office"
            ),
            redFlagsKo = listOf(
                "길거리나 카페에서 모르는 사람을 만나 현금 봉투를 전달받는 업무",
                "카카오톡으로 위조된 재직증명서나 위임장을 보내주며 출력해 보여주라고 지시",
                "ATM에서 100만원씩 쪼개어 주민번호를 바꿔가며 무통장 송금하라고 지시",
                "회사 사무실 방문이나 정식 근로계약서 없이 메신저로만 지시"
            ),
            koreanLegalRisksEn = "Korean courts treat cash couriers as co-principals or accomplices in voice phishing fraud (형법 제347조 사기방조죄). Even for first-time foreign students claiming ignorance, Korean courts routinely impose actual prison sentences (1 to 3 years) followed by immediate deportation and blacklisting.",
            koreanLegalRisksKo = "형법 제347조 사기죄의 공동정범 또는 방조범으로 기소됩니다. 최근 한국 법원은 '몰랐다'는 유학생 수거책에게도 예외 없이 징역 1~3년의 실형을 선고하고 있으며, 형기 종료 후 즉시 강제추방됩니다.",
            preventiveRulesEn = listOf(
                "Legitimate financial and real estate companies NEVER collect cash through temporary students on the street.",
                "Any job requiring you to deposit cash via ATM for someone else is 100% illegal.",
                "Verify employment permits with your university international office."
            ),
            preventiveRulesKo = listOf(
                "합법적인 금융회사나 공인중개사는 길거리에서 학생을 시켜 현금을 수거하지 않습니다.",
                "타인의 지시로 현금을 받아 ATM으로 무통장 입금하는 행위는 100% 범죄입니다.",
                "새로운 일자리를 구하기 전 학교 유학생지원센터에 반드시 상담하세요."
            ),
            helpline = EmergencyContact.POLICE
        ),

        ScamScenarioFlashcard(
            id = "SCENARIO_IMMIGRATION",
            category = ScamCategory.IMMIGRATION_VISA,
            titleEn = "Fake Immigration Office 'ARC Revocation & Deportation' Extortion",
            titleKo = "법무부 출입국관리사무소 사칭 '외국인등록증 말소·강제출국' 공갈",
            targetVictimEn = "All foreign visa holders (D-2, D-4, E-7, F-series) worried about visa status.",
            targetVictimKo = "비자 연장이나 체류 자격 박탈에 불안감을 느끼는 모든 외국인 체류자.",
            simulatedMessage = "[법무부 출입국·외국인정책본부] 알림: 귀하의 외국인등록증(ARC) 정보가 불법 금융거래에 도용되어 체류자격이 정지되었습니다. 오늘 17시까지 소명하지 않거나 범칙금(280만원) 미납 시 즉시 출국명령 처분됩니다. 긴급 상담: 02-3410-xxxx",
            sourceChannel = "Spoofed Caller ID Phone Call (+82-1345 or +82-2-...) / SMS",
            scamMechanismEn = "Criminals exploit international students' profound fear of losing their legal visa status. They claim your identity was stolen in a criminal case and demand immediate payment of 'investigation deposits' or 'bail fines' to prevent deportation.",
            scamMechanismKo = "비자가 취소되어 본국으로 쫓겨날 수 있다는 유학생의 공포심을 악용합니다. 신분증이 범죄에 도용되었으니 체류 자격을 유지하려면 보증금이나 범칙금을 특정 계좌로 송금하라고 압박합니다.",
            redFlagsEn = listOf(
                "Demanding urgent monetary fine payments within a few hours to stop deportation",
                "Claiming your ARC is suspended via a simple phone call or text message",
                "Instructing you not to tell anyone, including your university professor or friends",
                "Asking for photos of your passport, ARC front/back, or banking balances"
            ),
            redFlagsKo = listOf(
                "강제출국을 막으려면 몇 시간 이내에 돈이나 범칙금을 보내야 한다고 독촉",
                "전화나 문자 한 통으로 외국인등록증이 취소·정지되었다고 주장",
                "국가 기밀 수사라며 교수님이나 학교 국제처, 친구에게 절대 알리지 말라고 협박",
                "여권, 외국인등록증 앞뒤 사진, 통장 잔고 캡처 화면을 전송하라고 요구"
            ),
            koreanLegalRisksEn = "Under South Korean Immigration Law, deportation and visa revocation orders CANNOT be executed over the phone. The Ministry of Justice strictly delivers written notifications via certified mail (등기우편) with formal hearing rights. Officials NEVER request money transfers to private accounts.",
            koreanLegalRisksKo = "출입국관리법상 체류자격 취소나 강제퇴거는 전화로 일방 통보되지 않으며, 공식 서면(등기우편)을 통한 사전 의견제출 절차가 법으로 보장되어 있습니다. 법무부와 출입국 공무원은 어떠한 경우에도 계좌 송금이나 현금을 요구하지 않습니다.",
            preventiveRulesEn = listOf(
                "Hang up immediately and call the official Immigration Contact Center at 1345 (multilingual).",
                "Visit your university international students affairs office (국제교류처) for official verification.",
                "Never transfer money to any account claimed to belong to immigration officers."
            ),
            preventiveRulesKo = listOf(
                "즉시 전화를 끊고 외국인종합안내센터(1345)로 직접 전화하여 체류 상태를 확인하십시오.",
                "소속 대학교 국제교류처 유학생 담당자에게 해당 사실을 확인 요청하십시오.",
                "출입국 공무원 명의나 개인 명의 계좌로 돈을 송금하지 마십시오."
            ),
            helpline = EmergencyContact.IMMIGRATION
        ),

        ScamScenarioFlashcard(
            id = "SCENARIO_PROSECUTOR",
            category = ScamCategory.GOVERNMENT_IMPERSONATION,
            titleEn = "Seoul Central District Prosecutor 'Safe Asset Verification' Scam",
            titleKo = "서울중앙지검 검사 사칭 '국가안전계좌 자산 검증' 보이스피싱",
            targetVictimEn = "Non-native Korean speakers intimidated by formal legal Korean terminology.",
            targetVictimKo = "한국 사법 절차와 어려운 법률 용어에 익숙하지 않은 외국인 학생.",
            simulatedMessage = "[서울중앙지방검찰청] 귀하 명의로 개설된 농협 대포통장이 50억원대 자금세탁 금융범죄에 이용되었습니다. 피해자 구제를 위해 귀하 계좌의 모든 자산을 '금융감독원 국가안전계좌'로 일시 예치하여 결백을 입증하십시오. 불응 시 긴급체포영장 집행.",
            sourceChannel = "Cold Phone Call / KakaoTalk with fake prosecutor badge profile picture",
            scamMechanismEn = "Scammers pose as prosecutors or investigators from Seoul Central District Prosecutor's Office. They send fake official documents with seals and fake arrest warrants via KakaoTalk. They command the victim to transfer all money into a 'national safe custody account' (국가안전계좌).",
            scamMechanismKo = "서울중앙지검 검사를 사칭하며 카카오톡으로 가짜 구속영장과 공문을 보냅니다. 자금 출처 조사를 명목으로 모든 예금을 인출해 금융감독원 '국가안전계좌'로 이체하도록 강요합니다.",
            redFlagsEn = listOf(
                "Mentioning 'National Safe Account' (국가안전계좌) — this term DOES NOT exist in Korea!",
                "Sending arrest warrants or prosecution notices via KakaoTalk or Telegram",
                "Instructing you to go to a quiet room, cafe, or hotel and maintain call secrecy",
                "Ordering you to install an app from a web link (Citizen Kon clone / remote control spyware)"
            ),
            redFlagsKo = listOf(
                "'국가안전계좌', '안전보호계좌' 언급 — 대한민국 금융/수사기관에는 안전계좌가 없습니다!",
                "카카오톡이나 텔레그램으로 구속영장, 고소장, 검찰 공문 사진을 전송",
                "조용한 모텔이나 카페로 이동하여 아무에게도 전화하지 말고 통화를 유지하라고 강요",
                "보안 프로그램이라며 인터넷 링크를 통해 앱(.apk) 설치를 유도 (원격제어 악성 앱)"
            ),
            koreanLegalRisksEn = "Korean Prosecutors and Police NEVER conduct financial investigations via phone, never ask citizens to transfer money to prove innocence, and never issue arrest warrants via messenger apps. All legal warrants are executed in person by badge-bearing officers.",
            koreanLegalRisksKo = "검찰과 경찰은 전화로 금융 조사를 진행하지 않으며, 결백을 증명하기 위해 돈을 이체하라고 요구하지 않습니다. 메신저로 영장을 보내지 않으며, 모든 영장은 법관이 발부하여 수사관이 실물 원본을 제시해야 합니다.",
            preventiveRulesEn = listOf(
                "Hang up and dial the Prosecution Hotline at 1301 or Police at 112 to verify the investigator's name.",
                "Remember: 'Safe Account' (안전계좌) = 100% Scam.",
                "Never download any application from a link sent by a caller."
            ),
            preventiveRulesKo = listOf(
                "즉시 전화를 끊고 검찰청 콜센터(1301)나 경찰(112)로 전화해 수사관 이름을 조회하세요.",
                "'안전계좌'라는 단어가 나오는 순간 100% 보이스피싱임을 기억하십시오.",
                "전화 상대방이 보내주는 인터넷 링크에서 앱을 절대 설치하지 마십시오."
            ),
            helpline = EmergencyContact.PROSECUTION
        ),

        ScamScenarioFlashcard(
            id = "SCENARIO_PARCEL_APK",
            category = ScamCategory.DELIVERY_CUSTOMS_SMISHING,
            titleEn = "Korea Post Delivery Address Correction & Malicious APK Smishing",
            titleKo = "우체국·CJ대한통운 배송 불가 위장 '악성 APK 스미싱'",
            targetVictimEn = "International students expecting online shopping, packages from home, or dorm deliveries.",
            targetVictimKo = "본국에서 보낸 국제택배나 온라인 쇼핑 주문을 기다리는 유학생.",
            simulatedMessage = "[우체국] 고객님의 등기 택배가 도로명 주소지 불일치로 배송 중단되었습니다. 주소 정정 및 실시간 배송 조회: http://kpost-delivery.kr/update.apk",
            sourceChannel = "SMS text message with URL",
            scamMechanismEn = "The text contains a link disguised as a courier service. Clicking the link downloads an Android package file (.apk). Once installed, the trojan hijacks SMS verification codes, steals banking credentials, and intercepts phone calls to police.",
            scamMechanismKo = "택배 주소지 확인을 핑계로 링크를 누르게 하여 악성 앱(.apk)을 다운로드시킵니다. 앱이 설치되면 스마트폰의 모든 권한을 탈취하여 금융 인증서, 문자 인증번호를 훔치고 112 경찰 신고 전화까지 사기단으로 가로챕니다.",
            redFlagsEn = listOf(
                "URL ending with '.apk' or shortened links (bit.ly, tinyurl, unverified domains)",
                "Legitimate couriers NEVER ask you to download an .apk outside Google Play",
                "Demanding immediate address confirmation for a tracking number you don't recognize",
                "Browser prompts warning 'File might be harmful' during download"
            ),
            redFlagsKo = listOf(
                "링크 주소가 '.apk'로 끝나거나 출처가 불분명한 단축 URL",
                "정상적인 택배사는 구글 플레이스토어 외부에서 별도 APK 설치를 요구하지 않음",
                "본인이 주문하지 않았거나 모르는 운송장 번호로 긴급 주소 확인 요구",
                "다운로드 시 스마트폰에서 '유해한 파일일 수 있습니다' 경고 발생"
            ),
            koreanLegalRisksEn = "Installing malicious APKs can turn your smartphone into a botnet transmitter, sending thousands of spam smishing SMS messages to other Korean citizens using your phone number, leading to phone line termination and police questioning under the Information and Communications Network Act.",
            koreanLegalRisksKo = "악성 앱이 설치되면 본인 스마트폰이 대량 스미싱 발송 기지로 전락할 수 있습니다. 본인 번호로 수만 건의 스팸이 발송되어 정보통신망법 위반 혐의로 통신이 직권 해지되고 경찰 조사를 받게 될 수 있습니다.",
            preventiveRulesEn = listOf(
                "NEVER tap links ending in .apk. Android APK files install apps outside security vetting.",
                "Check delivery status only on official apps (Korea Post, CJ Logistics) from Google Play.",
                "Report smishing texts immediately to KISA at 118."
            ),
            preventiveRulesKo = listOf(
                "문자메시지에 포함된 링크, 특히 .apk로 끝나는 파일은 절대 다운로드하지 마십시오.",
                "택배 배송 조회는 공식 배송사 공식 웹사이트나 구글 플레이 정식 앱에서만 확인하십시오.",
                "의심스러운 스미싱 문자는 한국인터넷진흥원(118)으로 신고하십시오."
            ),
            helpline = EmergencyContact.KISA_CYBER
        ),

        ScamScenarioFlashcard(
            id = "SCENARIO_FAMILY_MESSENGER",
            category = ScamCategory.MESSENGER_PHISHING,
            titleEn = "Broken Screen Emergency & Convenience Store Gift Card Extortion",
            titleKo = "액정 파손 핑계 '편의점 구글 기프트카드 PIN 번호' 메신저 피싱",
            targetVictimEn = "International students maintaining contact with family or close campus friends.",
            targetVictimKo = "가족, 동기, 룸메이트와 메신저로 소통하는 유학생.",
            simulatedMessage = "엄마(또는 친구야) 나 지금 휴대폰 액정이 깨져서 수리 맡겼어. 전화는 안되고 컴퓨터 카톡으로 연락해. 지금 급하게 회원 인증 결제해야 하는데 편의점에서 구글 기프트카드 10만원권 5장 사서 뒷면 스크래치 긁고 핀번호 사진 찍어 보내줘.",
            sourceChannel = "KakaoTalk friend request with family photo / WhatsApp unknown number",
            scamMechanismEn = "Scammers clone profile photos from social media. They claim their screen is broken so they cannot talk on the phone. They ask the victim to urgently purchase Google Play or cultural gift cards and send PIN numbers, which are laundered within minutes.",
            scamMechanismKo = "SNS에서 프로필 사진을 캡처해 도용한 뒤, 핸드폰 액정이 깨져 통화가 불가능하다며 편의점 구글 기프트카드나 문화상품권을 사서 핀번호를 전송해 달라고 요구합니다. 전송된 핀번호는 수 분 내에 현금화됩니다.",
            redFlagsEn = listOf(
                "Excuses like 'broken phone screen' or 'in a meeting' preventing voice/video calls",
                "Requesting gift card PIN numbers, coupon codes, or unverified wire transfers",
                "High emotional urgency insisting you must act within 30 minutes",
                "Refusal to speak directly over normal phone call"
            ),
            redFlagsKo = listOf(
                "휴대폰 액정 파손, 통화 불가 핑계를 대며 음성 통화 및 영상 통화 회피",
                "편의점에서 구글 기프트카드, 문화상품권 핀번호 사진을 찍어 보내라는 요구",
                "30분 이내 결제해야 한다며 극도로 불안감을 조성",
                "기존에 저장된 번호가 아닌 새로운 아이디나 번호로 연락"
            ),
            koreanLegalRisksEn = "Gift card pin fraud allows criminals untraceable transactions. Once the PIN code is sent, recovery of funds is nearly impossible because gift card issuers cannot freeze decentralized digital pin redemptions once consumed.",
            koreanLegalRisksKo = "기프트카드 핀번호는 전송되는 즉시 세탁되어 회수가 사실상 불가능합니다. 은행 계좌와 달리 상품권 핀번호는 금융감독원의 긴급 지급정지 제도가 적용되지 않아 피해 구제가 매우 어렵습니다.",
            preventiveRulesEn = listOf(
                "ALWAYS call the person directly on their original known phone number before sending money.",
                "If they claim they cannot talk, ask a personal question only they would know (e.g., home hometown, pet name).",
                "Never buy gift cards or transmit PIN photos based solely on text messages."
            ),
            preventiveRulesKo = listOf(
                "돈이나 상품권을 요구받으면 반드시 기존에 알고 있던 원래 전화번호로 직접 음성 통화하십시오.",
                "통화가 불가능하다고 하면 오직 당사자만 알 수 있는 개인적인 질문을 던져 신원을 확인하세요.",
                "문자나 메신저만 믿고 편의점에서 기프트카드를 구매해 핀번호를 전송하지 마십시오."
            ),
            helpline = EmergencyContact.POLICE
        )
    )

    val quizQuestions: List<QuizQuestion> = listOf(
        QuizQuestion(
            id = "Q_BANK_CARD",
            category = ScamCategory.ILLEGAL_PART_TIME_JOB,
            questionEn = "You find an online part-time job offering 1,000,000 KRW daily. The employer asks you to send your unused Korean bank check card via quick courier for 'company tax settlement'. What should you do?",
            questionKo = "온라인에서 일당 100만원을 주는 아르바이트를 발견했습니다. 업체 측에서 '회사 세무 절세용'이라며 사용하지 않는 체크카드를 퀵서비스로 보내달라고 합니다. 어떻게 해야 할까요?",
            messageSnippet = "[당일지급] 체크카드 3일 대여 시 일당 100만원 즉시 입금. 퀵서비스 착불 발송 가능.",
            sourceChannel = "KakaoTalk Open Chat",
            optionsEn = listOf(
                "A) Send the card since you don't keep any money in that bank account anyway.",
                "B) Reject immediately! Renting or lending bank cards is illegal and leads to prison & deportation.",
                "C) Ask for a 50% advance payment first before handing over the card.",
                "D) Report it to your university professor so they can also apply for the job."
            ),
            optionsKo = listOf(
                "A) 어차피 잔고가 없는 통장이니 카드를 보내고 일당을 받는다.",
                "B) 즉시 거절한다! 통장·카드 대여는 징역형 및 강제퇴거 처벌을 받는 중범죄다.",
                "C) 카드를 건네주기 전에 먼저 일당의 50%를 선입금해 달라고 요청한다.",
                "D) 좋은 일자리이므로 학교 친구들에게도 추천해 함께 지원한다."
            ),
            correctIndex = 1,
            explanationEn = "Correct! Under the Electronic Financial Transactions Act, transferring or renting financial access media carries up to 5 years in prison or a 30M KRW fine. Foreigners are also subject to mandatory deportation under Immigration Law.",
            explanationKo = "정답입니다! 전자금융거래법상 타인에게 접근매체(카드/통장)를 대여·양도하는 것은 5년 이하의 징역 또는 3천만원 이하의 벌금에 처해지며, 유학생은 형사처벌 후 즉시 강제퇴거 처분을 받게 됩니다.",
            legalRiskNoteEn = "Electronic Financial Transactions Act Article 6 (Prohibition of Transfer of Means of Access)",
            legalRiskNoteKo = "전자금융거래법 제6조(접근매체의 양도·양수 금지) 및 출입국관리법 제46조"
        ),

        QuizQuestion(
            id = "Q_IMMIGRATION_CALL",
            category = ScamCategory.IMMIGRATION_VISA,
            questionEn = "You receive an SMS from '+82-1345' stating your ARC visa is revoked due to financial crime and you will be deported at 5 PM unless you pay a 2,800,000 KRW fine to a designated account. Is this legitimate?",
            questionKo = "'+82-1345' 번호로 문자가 와서 본인의 외국인등록증(ARC)이 금융범죄 연루로 취소되었으며, 오늘 17시까지 280만원의 범칙금을 입금하지 않으면 강제추방된다고 합니다. 사실일까요?",
            messageSnippet = "[출입국관리사무소] ARC 체류자격 취소 정지. 17시까지 범칙금 미납 시 즉시 강제출국 집행.",
            sourceChannel = "SMS (Spoofed Sender)",
            optionsEn = listOf(
                "A) Pay immediately to prevent police from coming to your dormitory.",
                "B) Scam! Korean Immigration never revokes visas via SMS or demands fine transfers to private accounts.",
                "C) Reply with your passport photo asking for a payment deadline extension.",
                "D) Go to an ATM and withdraw cash to hand over to the caller."
            ),
            optionsKo = listOf(
                "A) 기숙사로 경찰이 찾아오는 것을 막기 위해 서둘러 범칙금을 송금한다.",
                "B) 100% 사기다! 출입국사무소는 문자로 비자를 취소하거나 계좌 송금으로 범칙금을 요구하지 않는다.",
                "C) 기한을 연장해 달라는 답장과 함께 여권 사진을 찍어 보낸다.",
                "D) ATM으로 달려가 현금을 인출하여 상대방이 안내하는 곳으로 찾아간다."
            ),
            correctIndex = 1,
            explanationEn = "Correct! The Ministry of Justice strictly follows official written certified mail procedures for any immigration hearings. Immigration officers never request emergency wire transfers over the phone or SMS. Verify directly by dialing 1345.",
            explanationKo = "정답입니다! 법무부 출입국은 체류자격 관련 처분을 문자로 일방 통보하지 않으며 공식 등기우편으로 발송합니다. 공무원은 절대 계좌 이체를 요구하지 않습니다. 1345로 직접 전화해 체류 상태를 조회하세요.",
            legalRiskNoteEn = "Immigration Control Act Article 46 & Official Hearing Notification Rights",
            legalRiskNoteKo = "출입국관리법상 청문 절차 및 행정절차법 제21조(처분의 사전 통지)"
        ),

        QuizQuestion(
            id = "Q_PROSECUTION_SAFE_ACCOUNT",
            category = ScamCategory.GOVERNMENT_IMPERSONATION,
            questionEn = "A caller claiming to be Prosecutor Kim from the Seoul Central District Prosecutor's Office tells you to transfer all your bank savings to a 'National Safe Account' to prove you are innocent of money laundering. What is the truth?",
            questionKo = "서울중앙지검 김수사관이라며 전화가 와서 자금세탁 혐의를 벗으려면 모든 예금을 '금융감독원 국가안전계좌'로 일시 예치하라고 지시합니다. 진실은 무엇일까요?",
            messageSnippet = "[서울중앙지검] 모든 예금을 국가안전계좌로 전액 송금하여 검증받으십시오. 불응 시 구속.",
            sourceChannel = "Phone Call / KakaoTalk",
            optionsEn = listOf(
                "A) The 'Safe Account' (안전계좌) is a 100% fictional scam tactic that does not exist in Korea.",
                "B) If he shows a photo of his prosecutor badge on KakaoTalk, it is authentic and you must transfer.",
                "C) Transfer only 50% of your money to keep some savings safe.",
                "D) Ask the prosecutor to meet you at the bank to inspect the transfer receipt."
            ),
            optionsKo = listOf(
                "A) '국가안전계좌'는 대한민국에 존재하지 않는 100% 보이스피싱 사기 수법이다.",
                "B) 카카오톡으로 검사 신분증 사진을 보여주었으므로 진짜 검사이니 송금해야 한다.",
                "C) 전액 송금은 위험하니 절반만 송금하고 나머지는 지킨다.",
                "D) 은행 앞에서 검사와 직접 만나 이체 확인증을 주고받는다."
            ),
            correctIndex = 0,
            explanationEn = "Correct! South Korean police, prosecutors, and the Financial Supervisory Service NEVER use or maintain 'safe custody accounts' (안전계좌). Anyone mentioning a safe account is guaranteed to be a voice phishing scammer.",
            explanationKo = "정답입니다! 대한민국 경찰, 검찰, 금융감독원에는 '국가안전계좌'나 '안전보호계좌'라는 제도가 존재하지 않습니다. 이 단어를 언급하는 자는 100% 보이스피싱 범죄자입니다.",
            legalRiskNoteEn = "Special Act on the Prevention of Loss Caused by Telecommunications-based Financial Fraud",
            legalRiskNoteKo = "전기통신금융사기 피해 방지 및 피해금 환급에 관한 특별법"
        ),

        QuizQuestion(
            id = "Q_PARCEL_APK",
            category = ScamCategory.DELIVERY_CUSTOMS_SMISHING,
            questionEn = "You receive an SMS from Korea Post saying: '[Korea Post] Address error, delivery suspended. Confirm address & download app: http://bit.ly/kpost.apk'. Why is this dangerous?",
            questionKo = "우체국으로부터 '[우체국] 주소 불명 배송 불가. 주소 확인 및 앱 다운로드: http://bit.ly/kpost.apk' 문자가 도착했습니다. 왜 위험할까요?",
            messageSnippet = "[우체국] 주소 확인 및 앱 다운로드: http://bit.ly/kpost.apk",
            sourceChannel = "SMS Text",
            optionsEn = listOf(
                "A) It is normal because all Korean couriers distribute apps via .apk links.",
                "B) Tapping the link downloads malware (.apk) that steals SMS OTPs and hijacks phone calls.",
                "C) It only checks if your dormitory room number is spelled correctly.",
                "D) You will be charged an international roaming fee by clicking the link."
            ),
            optionsKo = listOf(
                "A) 한국 택배사는 원래 편의를 위해 .apk 링크로 앱을 배포하므로 정상이다.",
                "B) 링크를 누르면 스마트폰에 악성 앱(.apk)이 설치되어 금융 인증서와 SMS 인증번호를 탈취당한다.",
                "C) 기숙사 방 호수가 올바른지만 확인하는 주소 정정 사이트일 뿐이다.",
                "D) 단순히 해외 로밍 데이터 요금만 추가로 부과되는 안내 문자다."
            ),
            correctIndex = 1,
            explanationEn = "Correct! Android APK files outside the Google Play Store can contain sophisticated remote control spyware that intercepts banking credentials and forwards incoming calls. Official couriers never distribute APK files via SMS.",
            explanationKo = "정답입니다! 구글 플레이스토어가 아닌 문자 링크를 통한 APK 설치는 폰에 악성코드를 심어 인증서, 금융정보, 통화 가로채기 권한을 탈취하는 전형적인 스미싱입니다. 즉시 삭제하고 118에 신고하세요.",
            legalRiskNoteEn = "Act on Promotion of Information and Communications Network Utilization and Information Protection",
            legalRiskNoteKo = "정보통신망 이용촉진 및 정보보호 등에 관한 법률 제48조(악성프로그램 전달 금지)"
        ),

        QuizQuestion(
            id = "Q_SAFE_CAMPUS_BASELINE",
            category = ScamCategory.NONE,
            questionEn = "Your classmate Ji-hoon sends you a KakaoTalk: 'Hey Sarah, are you coming to the central library study room at 3 PM for our team project meeting?' What is the risk level?",
            questionKo = "학과 동기 지훈이가 카톡으로 '사라야, 오늘 3시에 중앙도서관 스터디룸에서 팀 프로젝트 회의하는 거 맞지?'라고 물어봅니다. 위험도는 어떨까요?",
            messageSnippet = "Hey Sarah, are you coming to the central library study room at 3 PM for our team project meeting?",
            sourceChannel = "KakaoTalk",
            optionsEn = listOf(
                "A) Dangerous: It mentions a library which could be a scam front.",
                "B) High Risk: Asking to meet always indicates cash courier recruitment.",
                "C) Safe: Normal daily campus communication with no urgent money, card, or link demands.",
                "D) Suspicious: You should report Ji-hoon to the National Police immediately."
            ),
            optionsKo = listOf(
                "A) 위험: 도서관이라는 장소가 사기 접선 장소일 수 있다.",
                "B) 고위험: 만남을 요청하는 것은 현금 수거책 포섭일 가능성이 높다.",
                "C) 안전: 금전 요구, 링크, 카드 대여가 없는 정상적인 대학 캠퍼스 일상 대화다.",
                "D) 의심: 경찰청 112에 지훈이를 즉시 신고해야 한다."
            ),
            correctIndex = 2,
            explanationEn = "Correct! This is a completely safe, ordinary academic communication. BridgeGuard is designed to distinguish real university life from coercion and phishing threats.",
            explanationKo = "정답입니다! 어떠한 금전 요구나 의심스러운 링크, 공갈 협박이 없는 정상적인 학교 생활 대화입니다. BridgeGuard는 일상 대화와 실제 사기 위협을 정확하게 구별합니다.",
            legalRiskNoteEn = "Normal Non-Coercive Campus Interaction",
            legalRiskNoteKo = "일반 정상 메시지 (위험 요소 없음)"
        ),

        QuizQuestion(
            id = "Q_CASH_COURIER_JOB",
            category = ScamCategory.ILLEGAL_PART_TIME_JOB,
            questionEn = "A part-time job recruiter asks you to meet a customer at a subway station, collect an envelope containing 15,000,000 KRW in cash, and deposit it into an ATM in 1M KRW increments. What happens if you do this?",
            questionKo = "아르바이트 모집자가 지하철역에서 고객을 만나 1,500만원이 든 현금 봉투를 전달받은 뒤, ATM기에서 100만원씩 쪼개어 무통장 입금하라고 합니다. 이 일을 수행하면 어떻게 될까요?",
            messageSnippet = "[고액알바] 지하철역에서 봉투 수령 후 ATM 무통장 입금. 건당 수수료 30만원 즉시 지급.",
            sourceChannel = "Telegram / Job Board",
            optionsEn = listOf(
                "A) You earn honest pocket money for simple courier tasks.",
                "B) You are arrested by police as a voice phishing courier accomplice (수거책) and face prison & deportation.",
                "C) The bank will give you a VIP student customer reward for large cash deposits.",
                "D) As long as you didn't know it was voice phishing, you have zero legal responsibility in Korea."
            ),
            optionsKo = listOf(
                "A) 단순 심부름이므로 정당하게 일당 30만원을 벌 수 있다.",
                "B) 보이스피싱 범죄의 '현금 수거책' 공범으로 경찰에 긴급 체포되어 징역형 및 강제퇴거된다.",
                "C) 거액을 입금해 주었으므로 은행에서 우수 유학생 표창을 받는다.",
                "D) 사기인 줄 몰랐다고 진술하면 법적 책임이 전혀 없다."
            ),
            correctIndex = 1,
            explanationEn = "Correct! Korean law strictly prosecutes cash couriers as criminal accomplices (사기방조죄). Korean courts consistently reject the excuse of 'I didn't know', sentencing students to actual prison time followed by deportation.",
            explanationKo = "정답입니다! 한국 법원은 현금 수거책을 보이스피싱 공범으로 엄벌하고 있습니다. '몰랐다'는 변명은 통하지 않으며, 실형 선고 및 출국 후 한국 재입국이 영구 금지될 수 있습니다.",
            legalRiskNoteEn = "Criminal Act Article 347 (Fraud & Aiding Fraudulent Crimes)",
            legalRiskNoteKo = "형법 제347조(사기) 및 제32조(종범/방조범)"
        ),

        QuizQuestion(
            id = "Q_BANK_SUSPEND_PHISH",
            category = ScamCategory.BANKING_FINANCIAL,
            questionEn = "You receive: 'URGENT: Your bank account has been temporarily suspended due to suspicious activity. Verify your identity immediately by clicking: http://secure-bank-verify.example.com'. How should you handle this?",
            questionKo = "'[긴급] 이상 거래로 고객님의 은행 계좌가 일시 정지되었습니다. 즉시 아래 링크를 눌러 본인인증을 완료하세요: http://secure-bank-verify.example.com' 문자를 받았습니다. 어떻게 대응해야 할까요?",
            messageSnippet = "URGENT: Your bank account has been temporarily suspended due to suspicious activity. Verify your identity immediately by clicking: http://secure-bank-verify.example.com",
            sourceChannel = "SMS / Messenger",
            optionsEn = listOf(
                "A) Click immediately and type your online banking ID, password, and OTP to restore access.",
                "B) 100% Scam! Real Korean banks never send unverified HTTP links demanding immediate identity verification. Log in directly on your bank's official app.",
                "C) Reply asking the bank manager to call your dorm room.",
                "D) Forward the message to fellow international students to warn them."
            ),
            optionsKo = listOf(
                "A) 계좌 정지를 막기 위해 즉시 링크를 클릭하고 은행 아이디와 비밀번호, OTP를 입력한다.",
                "B) 100% 피싱 사기! 대한민국의 공인 은행은 문자 링크로 긴급 본인인증을 요구하지 않는다. 공식 은행 앱으로 직접 확인한다.",
                "C) 은행 담당자에게 전화해 달라는 답장 문자를 보낸다.",
                "D) 링크가 안전한지 확인하기 위해 동기 유학생들에게 링크를 전달한다."
            ),
            correctIndex = 1,
            explanationEn = "Correct! Korean banks and the Financial Supervisory Service NEVER send urgent SMS links demanding personal credentials or identity verification. If you receive such a link, it is a phishing site designed to steal your credentials.",
            explanationKo = "정답입니다! 대한민국 은행과 금융감독원은 문자메시지 링크를 통해 계좌 인증이나 비밀번호 입력을 절대 요구하지 않습니다. 의심스러운 링크는 절대 누르지 마시고 공식 은행 앱에서 직접 계좌 상태를 확인하세요.",
            legalRiskNoteEn = "Special Act on Prevention of Loss Caused by Telecommunications-based Financial Fraud",
            legalRiskNoteKo = "전기통신금융사기 피해 방지 및 피해금 환급에 관한 특별법 및 전자금융거래법"
        ),

        QuizQuestion(
            id = "Q_VOUCHER_LURE",
            category = ScamCategory.PHISHING_CREDENTIAL,
            questionEn = "You get a text: 'Hi, Go here www.copunggo.com and claim your 2000won gift voucher.' Why is this a smishing trap?",
            questionKo = "'안녕하세요, www.copunggo.com 에 접속하여 2000원 상품권 바우처를 수령하세요.'라는 문자를 받았습니다. 왜 위험한 스미싱 함정일까요?",
            messageSnippet = "Hi, Go here www.copunggo.com and claim your 2000won gift voucher.",
            sourceChannel = "SMS / KakaoTalk",
            optionsEn = listOf(
                "A) It is safe because Coupang often uses domains like copunggo.com for small coupons.",
                "B) Typo-squatting Phishing! Scammers forge brand names (copunggo instead of coupang.com) with small rewards to lure victims into entering personal data or installing malware.",
                "C) You only risk losing 2,000 KRW, so clicking is harmless.",
                "D) It is an official welfare grant from the Korean government."
            ),
            optionsKo = listOf(
                "A) 쿠팡은 원래 소액 이벤트용으로 copunggo.com 같은 도메인을 사용하므로 안전하다.",
                "B) 유사 도메인 피싱! 사기범들은 쿠팡을 사칭한 가짜 도메인(copunggo)과 소액 쿠폰을 미끼로 개인정보를 탈취하거나 악성코드를 심는다.",
                "C) 2,000원은 소액이므로 링크를 눌러도 큰 피해가 없다.",
                "D) 한국 정부가 외국인 유학생에게 지급하는 공식 복지 지원금이다."
            ),
            correctIndex = 1,
            explanationEn = "Correct! Scammers create fake lookalike domains imitating popular platforms like Coupang. They use low-value gift vouchers as bait to harvest phone numbers and credentials. Legitimate coupons only exist inside the official Coupang app or at coupang.com.",
            explanationKo = "정답입니다! 유명 쇼핑몰(쿠팡)의 이름을 교묘하게 바꾼 가짜 도메인(copunggo)을 사용해 소액 상품권을 미끼로 던지는 전형적인 스미싱입니다. 쿠팡의 공식 도메인은 coupang.com이며, 외부 링크 바우처는 사기입니다.",
            legalRiskNoteEn = "Act on Promotion of Information and Communications Network Utilization (Article 48)",
            legalRiskNoteKo = "정보통신망 이용촉진 및 정보보호 등에 관한 법률 제48조(악성프로그램 전달 금지)"
        )
    )

    val articles: List<KnowledgeArticle> = listOf(
        KnowledgeArticle(
            id = "ART_CARD_RENTAL",
            titleEn = "Bank Card & Account Rental: The Electronic Financial Transactions Act",
            titleKo = "통장·체크카드 대여 금지: 전자금융거래법의 진실",
            category = ScamCategory.ILLEGAL_PART_TIME_JOB,
            lawNameEn = "Electronic Financial Transactions Act (Articles 6 & 49)",
            lawNameKo = "전자금융거래법 제6조 및 제49조",
            penaltyEn = "Up to 5 years imprisonment or up to 30,000,000 KRW fine, mandatory deportation, civil damages liability.",
            penaltyKo = "5년 이하의 징역 또는 3천만원 이하의 벌금, 출입국 강제퇴거 및 민사 손해배상 책임.",
            corePrincipleEn = "Your Korean bank account and check card are strictly personal. Lending them to anyone for any reason is a crime in South Korea.",
            corePrincipleKo = "한국의 은행 통장과 체크카드는 본인 전용입니다. 어떠한 이유로든 타인에게 양도·대여하는 행위는 그 자체로 형사 처벌 대상입니다.",
            keyPointsEn = listOf(
                "Claiming 'I thought it was tax reduction' or 'I didn't know' is not accepted by Korean courts.",
                "Once flagged, all your financial accounts in Korea are frozen for at least 1 year.",
                "Victims of voice phishing can sue you civilly to recover all stolen funds routed through your account.",
                "Mandatory deportation order issued by the Immigration Office upon criminal conviction."
            ),
            keyPointsKo = listOf(
                "'세금 절세용인 줄 알았다', '외국인이라 몰랐다'는 법정에서 인정되지 않습니다.",
                "대포통장 명의인으로 등록되면 1년간 모든 은행 신규 계좌 개설 및 비대면 거래가 정지됩니다.",
                "보이스피싱 피해자가 본인을 상대로 민사 손해배상 청구 소송을 제기하여 빚을 지게 됩니다.",
                "벌금형 이상의 처벌을 받을 경우 출입국관리법에 의해 강제출국 및 입국금지 처분을 받습니다."
            ),
            helpline = EmergencyContact.FINANCIAL_SUPERVISORY_SERVICE
        ),

        KnowledgeArticle(
            id = "ART_IMMIGRATION_RIGHTS",
            titleEn = "Foreign Resident Rights & How Korean Immigration Actually Operates",
            titleKo = "외국인 유학생 권리 및 출입국관리사무소의 실제 업무 방식",
            category = ScamCategory.IMMIGRATION_VISA,
            lawNameEn = "Immigration Control Act (Articles 46 & 89)",
            lawNameKo = "출입국관리법 제46조 및 제89조",
            penaltyEn = "Extortion & Fraud by impersonation of public officials is a felony under Criminal Act Art. 118.",
            penaltyKo = "공무원 자격 사칭 및 공갈은 형법 제118조 등에 의해 중형에 처해지는 범죄입니다.",
            corePrincipleEn = "Korean Immigration officers NEVER demand wire transfers, fine deposits, or card photos over a phone call.",
            corePrincipleKo = "법무부 출입국 공무원은 절대 전화를 걸어 계좌 이체, 범칙금 예치, 신분증 사진 전송을 요구하지 않습니다.",
            keyPointsEn = listOf(
                "All official visa decisions and administrative measures must be sent via written certified mail (등기우편).",
                "Foreign students have the legal right to an advance notice and formal hearing before any deportation decision.",
                "Caller ID '+82-1345' can be forged using international VoIP spoofing services.",
                "Always verify directly by hanging up and calling 1345 yourself from a safe phone."
            ),
            keyPointsKo = listOf(
                "모든 비자 처분 및 행정 통보는 법적으로 서면 등기우편으로 송달되어야 유효합니다.",
                "유학생은 체류자격 관련 불이익 처분 전 공식 소명 및 청문 권리를 가집니다.",
                "발신번호 '1345'는 인터넷 전화 중계기를 통해 얼마든지 위조(스푸핑)될 수 있습니다.",
                "의심스러운 연락을 받으면 전화를 끊고 본인이 직접 1345에 걸어 확인해야 합니다."
            ),
            helpline = EmergencyContact.IMMIGRATION
        ),

        KnowledgeArticle(
            id = "ART_SAFE_ACCOUNT_MYTH",
            titleEn = "The 'National Safe Account' Fallacy (안전계좌의 허구)",
            titleKo = "'국가안전계좌'는 존재하지 않습니다: 수사기관 사칭 사기",
            category = ScamCategory.GOVERNMENT_IMPERSONATION,
            lawNameEn = "Criminal Act (Articles 118 & 347)",
            lawNameKo = "형법 제118조(공무원자격의 사칭) 및 제347조(사기)",
            penaltyEn = "Victims lose 100% of transferred assets to overseas laundering rings within minutes.",
            penaltyKo = "사기범 계좌로 돈이 넘어가는 순간 몇 분 안에 현금화되어 회수가 극도로 어려워집니다.",
            corePrincipleEn = "Neither the Police, the Prosecutor's Office, nor the FSS ever holds or operates 'Safe Accounts' for citizen funds.",
            corePrincipleKo = "검찰, 경찰, 금융감독원은 시민의 자산을 보관하는 '안전계좌'나 '임시 예치 계좌'를 일절 운영하지 않습니다.",
            keyPointsEn = listOf(
                "If anyone mentions 'Safe Account' (안전계좌), it is 100% a scam. Hang up immediately.",
                "Prosecutors will never issue an arrest warrant over KakaoTalk or Telegram.",
                "Official summonses (출석요구서) are delivered by post, never through private messaging apps.",
                "Call 1301 (Prosecution) or 112 (Police) to confirm whether a prosecutor actually exists."
            ),
            keyPointsKo = listOf(
                "'안전계좌'라는 말이 나오는 순간 100% 보이스피싱이므로 즉시 전화를 끊으십시오.",
                "검찰은 카카오톡이나 텔레그램 메신저로 공문이나 구속영장을 전송하지 않습니다.",
                "정식 수사 출석요구서는 등기우편으로 발송되며 담당 검사실 번호가 기재되어 있습니다.",
                "검찰청 콜센터 1301 또는 112로 전화하여 수사관 실제 재직 여부를 확인하세요."
            ),
            helpline = EmergencyContact.PROSECUTION
        )
    )

    val goldenTimeSteps: List<GoldenTimeStep> = listOf(
        GoldenTimeStep(
            stepNumber = 1,
            titleEn = "Minute 0–5: Request Emergency Account Freeze (지급정지)",
            titleKo = "0~5분: 긴급 계좌 지급정지 요청 (가장 중요!)",
            urgencyLevel = "CRITICAL / 최우선",
            actionEn = "Call 112 (Police) or 1332 (FSS) IMMEDIATELY. State: 'I am a foreign student and just transferred money to a voice phishing scammer.' Provide the scammer's bank name and account number. They will execute an emergency freeze on the recipient account before money is withdrawn at an ATM.",
            actionKo = "즉시 112(경찰청) 또는 1332(금융감독원)에 전화하여 '보이스피싱 피해로 돈을 송금했습니다'라고 알리세요. 사기범의 은행명과 계좌번호를 불러주면 즉시 해당 계좌의 출금을 동결(지급정지)시킬 수 있습니다.",
            contactNumber = "112",
            agencyNameEn = "National Police Emergency Hotline",
            agencyNameKo = "경찰청 112 긴급신고"
        ),

        GoldenTimeStep(
            stepNumber = 2,
            titleEn = "Minute 5–10: Airplane Mode & Disconnect Network",
            titleKo = "5~10분: 비행기 탑승 모드 전환 및 악성 앱 차단",
            urgencyLevel = "HIGH / 긴급",
            actionEn = "If you clicked an APK link or downloaded an app sent by the scammer, turn on AIRPLANE MODE immediately to cut Wi-Fi and mobile data. This prevents the spyware from uploading your contacts, photos, and interception data. Do not reboot if it requests admin privileges.",
            actionKo = "사기범이 보낸 링크(.apk)를 눌렀거나 앱을 설치했다면, 즉시 '비행기 탑승 모드'를 켜서 인터넷과 데이터를 차단하십시오. 스마트폰에 심어진 악성 앱이 추가 정보를 유출하거나 통화를 가로채지 못하도록 막아야 합니다.",
            contactNumber = "118",
            agencyNameEn = "KISA Internet & Cyber Security Center",
            agencyNameKo = "한국인터넷진흥원 해킹·스미싱 상담 118"
        ),

        GoldenTimeStep(
            stepNumber = 3,
            titleEn = "Minute 10–30: Preserve Evidence for Police Report",
            titleKo = "10~30분: 증거 자료 캡처 및 경찰서 방문 접수",
            urgencyLevel = "IMPORTANT / 증거 확보",
            actionEn = "Take screenshots of all chat conversations (KakaoTalk/Telegram), phone call logs, bank transfer receipts, and the recipient bank account details. Visit the nearest police station (경찰서) with your ARC/passport to file an Incident & Accident Confirmation Certificate (사건사고고사실확인원).",
            actionKo = "통화 기록, 메신저 대화 내용, 송금 확인증(은행 앱에서 발급 가능), 사기범 계좌번호를 모두 캡처하여 저장하세요. 외국인등록증을 지참하고 가까운 경찰서(사이버수사팀/경제범죄수사팀)를 방문하여 '사건사고사실확인원'을 발급받으세요.",
            contactNumber = "112",
            agencyNameEn = "Local Police Station (사이버수사팀)",
            agencyNameKo = "인근 경찰서 민원실 및 사이버수사팀"
        ),

        GoldenTimeStep(
            stepNumber = 4,
            titleEn = "Day 1: University International Office & Visa Counseling",
            titleKo = "1일 이내: 대학교 국제교류처 및 1345 상담",
            urgencyLevel = "VISA PROTECTION / 체류 보호",
            actionEn = "Inform your university International Student Support Office (국제교류처) immediately. They can provide translation assistance, legal counseling references, and coordinate with the Immigration Office so your visa status is not unfairly compromised due to being a scam victim.",
            actionKo = "소속 대학교 유학생지원센터(국제교류처) 담당 선생님께 즉시 사실을 알리세요. 통역 지원, 무료 법률 상담 연계, 출입국 피해자 소명 절차 등을 지원받을 수 있어 유학 비자를 안전하게 보호할 수 있습니다.",
            contactNumber = "1345",
            agencyNameEn = "Korea Immigration Service Center",
            agencyNameKo = "외국인종합안내센터 (1345, 20개 국어 지원)"
        )
    )

    fun calculateScore(correctCount: Int, total: Int): QuizScoreSummary {
        val pct = if (total > 0) (correctCount * 100) / total else 0
        val (rankEn, rankKo) = when {
            pct == 100 -> "🛡️ Scam Shield Master (사기 방어 최고 등급)" to "🛡️ 완벽한 사기 방어 마스터"
            pct >= 80 -> "✅ Vigilant Guard (주의 깊은 방어자)" to "✅ 우수한 사기 식별 역량 보유"
            pct >= 60 -> "⚠️ Moderate Awareness (기본 주의 필요)" to "⚠️ 일부 사기 수법에 취약함 (복습 권장)"
            else -> "🚨 High Vulnerability (위험군 - 집중 학습 필요)" to "🚨 고위험군: 한국 법령 및 사례 집중 학습 필요"
        }
        val (advEn, advKo) = when {
            pct >= 80 -> "Excellent! You understand the key scam mechanisms and Korean legal realities. Keep BridgeGuard active for real-time notification protection." to "훌륭합니다! 한국 내 주요 사기 수법과 법령을 정확하게 이해하고 있습니다. 실시간 알림 방패를 계속 켜두세요."
            pct >= 60 -> "Good effort. Pay close attention to bank card rental rules and the fact that 'Safe Accounts' do not exist in Korea." to "양호합니다. 특히 체크카드 대여의 형사 처벌 위험과 국가안전계좌의 허구성을 집중적으로 복습하세요."
            else -> "Warning: You are vulnerable to common scam traps targeting foreign students in Korea. Please read the Casebook and Legal Articles carefully." to "주의: 한국 유학생을 타겟으로 한 피싱 사기에 노출될 위험이 높습니다. 유형별 사례집과 법령 가이드를 꼼꼼히 확인하세요."
        }

        return QuizScoreSummary(
            totalQuestions = total,
            correctCount = correctCount,
            percentage = pct,
            rankTitleEn = rankEn,
            rankTitleKo = rankKo,
            adviceEn = advEn,
            adviceKo = advKo
        )
    }
}
