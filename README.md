# PUBSERVE

<img src="https://img.shields.io/badge/platform-Android%2010%2B-blue" />
<img src="https://img.shields.io/badge/language-Java-red" />
<img src="https://img.shields.io/badge/minSdk-29-brightgreen" />

복무일 계산과 연가/병가 관리 기능을 갖춘 Android 앱입니다.  
전역일까지 남은 기간과 남은 휴가 일수를 직관적으로 확인할 수 있습니다.

---

## 다운로드

### [최신 버전 다운로드](https://github.com/HotSpicyMango/GONG-IK/releases/latest/download/pubserve.apk)<br>
※ 설치 전 '출처를 알 수 없는 앱' 설치 허용이 필요합니다.
### [변경사항](https://github.com/HotSpicyMango/GONG-IK/releases/latest)<br>
※ 클릭 시 이동됩니다.

---

## 주요 기능

- 입영일 선택 시 전역일 자동 계산 (복무기간 21개월 기준)
- 연가(1년차 15일/2년차 13일), 병가(30일)를 일·시간·분 단위로 관리 (1일 = 8시간)
- 반차(4시간)·1일 빠른 입력 및 차감 직후 실행 취소
- 입영 1주년이 지나면 1년차 연가 자동 숨김 (보이기/숨기기 전환 가능)
- 실시간 D-Day 및 복무 진행률 표시
- 자동 저장, 휴가 기록을 유지한 입영일 변경, 연가/병가 초기화 및 전체 초기화
- 시스템 다크모드 연동
- 간결하고 직관적인 사용자 인터페이스
- 하단 `정보` 탭에서 연가·병가·공가·청원·특별휴가 등 제도 안내 제공  
  (※ 제공된 정보는 참고용이며, 정확한 확인은 담당 복무지도관에게 문의해야 합니다. 개발자는 사용 중 발생할 수 있는 불이익에 대해 책임지지 않습니다.)

---

## 스크린샷

<div>
  <img width="200" alt="Image" src="https://github.com/user-attachments/assets/4c794b6f-907c-4db2-9581-aa0e086e4e9a" />
  <img width="200" alt="Image" src="https://github.com/user-attachments/assets/4da70ec8-947b-4a26-92f4-a4a6d92c030d" />
  <img width="200" alt="Image" src="https://github.com/user-attachments/assets/972dac25-6d99-436f-9eff-356257eb922b" />
  <img width="200" alt="Image" src="https://github.com/user-attachments/assets/1e741f69-f264-4890-b7ef-ac6a338c7031" />
</div>

---

## 사용 방법

1. 첫 실행 시 표시되는 안내 창에서 복무 시작일(입영일)을 선택하고 `확인`을 누릅니다.
2. 사회복무포털에서 본인의 사용한 연가/병가 일수를 확인합니다.
3. `사용 기록하기`를 눌러 해당 일수만큼 일·시간·분 단위로 입력 후 `적용`을 누르면 자동 차감됩니다.
4. 입영일만 잘못 골랐다면 메인 화면 상단의 `⋮` → `입영일 변경`에서 휴가 기록을 유지한 채 바꿀 수 있습니다.
5. 휴가를 잘못 입력했다면 차감 직후 표시되는 `실행 취소`를 누르거나, 메인 화면 상단의 `⋮` → `초기화`에서 초기화할 수 있습니다.
   - `연가/병가 초기화`: 입영일은 유지하고 휴가 잔여량만 기본값으로 되돌립니다.
   - `전체 초기화`: 입영일, 전역일, 휴가 기록을 모두 지우고 처음 설정 화면으로 돌아갑니다.

---

## 개인정보 및 보안

- 본 앱은 인터넷 연결이 필요하지 않습니다.
- 어떠한 기기 권한도 요청하지 않으며, 개인정보를 수집하거나 외부로 전송하지 않습니다.
- 모든 데이터는 사용자 기기 내부에 저장됩니다. 단, 기기에서 Android 백업을 켜 둔 경우 사용자의 Google 계정에 함께 백업될 수 있습니다.

---

## 제작 의도

사회복무포털은 사용한 연가와 병가만 제공하여  
남은 일수를 직관적으로 파악하기 어려웠습니다.  
기존 앱은 불필요한 기능이 많거나 광고가 포함되어 있어  
보다 단순하고 광고 없는 개인용 앱이 필요하다고 판단하여 직접 제작하게 되었습니다.

---

## 피드백 및 iOS 관련 안내

본 앱은 개인 사용을 목적으로 제작되었으며, 기능은 이미 충분히 구현되어 있습니다.  
따라서 추가적인 피드백 및 기능 요청은 받지 않습니다.  
또한, iOS 버전은 제작 계획이 없습니다.

---

## License

#### THIS PROJECT IS LICENSED UNDER THE MIT LICENSE. <br> COPYRIGHT (c) 2025 MINGYU OH

##### Permission is hereby granted, free of charge, to any person obtaining a copy  of this software and associated documentation files (the "Software"), to deal  in the Software without restriction, including without limitation the rights  to use, copy, modify, merge, publish, distribute, sublicense, and/or sell  copies of the Software, and to permit persons to whom the Software is  furnished to do so, subject to the following conditions:

##### The above copyright notice and this permission notice shall be included in  all copies or substantial portions of the Software.

##### THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR  IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,  FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE  AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER  LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,  OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE  SOFTWARE.
