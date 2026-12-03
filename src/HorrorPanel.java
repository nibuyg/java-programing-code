import java.awt.*;
import java.awt.event.*;
import java.util.Random;
import javax.swing.*;
import move.ViewPanel;
import move.ObjectByKey;
// 호러 패널 : 뷰 패널에 이벤트 칸 판정, 맵 교체, 그림자 추격을 추가
public class HorrorPanel extends ViewPanel
{
	protected HorrorObject player;
	protected Shadow shadow = null;
	protected int count = 0, speed = 3, lastX, lastY, mapNo = 1;
	protected final String imagePath;
	protected Image mark;   // 조사할 수 있을 때 머리 위에 뜨는 ! 그림
	protected String[] dialog = null;    // 맵 위에 띄운 대화 카드 (없으면 null)
	protected Image dialogImage = null;  // 대화 카드의 그림 (없으면 null)
	protected int choice = 0;            // 대화창에서 고른 항목 (0 또는 1)
	protected long dialogTime = 0;       // 대화창을 연 시각 (스페이스를 누른 채로 바로 넘어가지 않게)
	protected int steps = 0;             // 걸은 칸 수 (발소리용)
	protected int frame = 0;             // 그린 횟수 (STEP_FRAMES번에 1번 게임 진행)
	protected int fade = 0;              // 맵이 바뀐 직후 검은 화면의 진하기 (255 → 0으로 점점 밝아짐)
	// ===== 놀람 연출 =====
	protected Effect effect = new Effect();   // 흔들림, 번쩍임, 깜빡임, 글리치, 가짜 오류창
	protected String delayedFx = "";          // 조금 뒤에 시작할 연출 (맵에 들어오자마자 깜빡이면 페이드에 가려져서)
	protected int delayFrames = 0;
	protected boolean corruptNext = false, corrupt = false;  // 다음 대화창 글자를 "나가지마"로 오염시킬지
	protected int corruptStart = 0;
	protected Image face;                     // 2장 복도 창문 속 얼굴 (임시 그림)
	protected int faceTimer = 0;
	protected boolean follow = false;         // 따라오는 발소리
	protected int followDelay = 0, lastMoveFrame = 0;
	protected boolean extraStepDone = true;
	protected boolean behind = false;         // 뒤돌아보면 있다
	protected int lastFacing = 0, ghostTimer = 0, ghostCooldown = 0, ghostX = 0, ghostY = 0;
	protected Image ghost;
	// ===== 일시정지 메뉴와 할 일 힌트 =====
	protected boolean paused = false;         // ESC 일시정지 메뉴가 떠 있는지
	protected int pauseChoice = 0;            // 0 계속하기, 1 처음부터, 2 게임 종료
	protected final String[] pauseMenu = { "계속하기", "처음부터 (타이틀로)", "게임 종료" };
	protected String hintText = "";           // H키를 누르면 보여줄 지금 할 일
	protected int hintTimer = 0;              // 남은 표시 시간 (프레임)
	// ===== 메모 다시 보기, 맵 이름, 추격 연출 =====
	protected boolean memoOpen = false;       // M키 메모장이 떠 있는지
	protected int memoChoice = 0;             // 메모장에서 고른 메모 (0 ~ 7)
	protected final int[] memoEvents = { 12, 21, 32, 51, 61, 71, 81, 41 };   // 메모1 ~ 메모8이 있는 이벤트 번호
	protected int nameTimer = 0;              // 맵에 들어오면 가운데에 맵 이름 (점점 사라짐)
	protected int heartTimer = 0;             // 다음 심장 소리까지 남은 프레임

	public HorrorPanel( HorrorObject character, final String imagePath ) {
		super( character );
		this.player = character;
		this.imagePath = imagePath;
		this.mark = new ImageIcon( imagePath + "mark.png" ).getImage();
		this.face = new ImageIcon( imagePath + "face_window.png" ).getImage();
		this.ghost = new ImageIcon( imagePath + "shadow.png" ).getImage();
		addKeyListener( new DialogKey() );   // 대화창 조작 키
		this.lastX = character.x();
		this.lastY = character.y();
		timer.setDelay( 25 );   // 화면은 0.025초마다 다시 그림 (게임 진행은 6번에 1번 = 0.15초마다)
	}

	// 최신 정보 업데이트(Override) : 매 프레임 걷는 모습을 움직이고, STEP_FRAMES 프레임에 1번 게임 진행
	@Override
	protected void update() {
		// 일시정지 중이면 모두 멈춤 (메뉴 조작은 DialogKey에서)
		if ( paused || memoOpen ) {
			player.stop();
			return;
		}
		if ( hintTimer > 0 )
			hintTimer--;
		if ( nameTimer > 0 )
			nameTimer--;
		// 그림자가 가까우면 심장 소리 : 가까울수록 빨리 뜀 (빠른 추격은 추격 배경음에 심장 소리가 있음)
		if ( ( shadow != null ) && ( speed > 3 ) && ( dialog == null ) ) {
			int distance = shadowDistance();
			if ( heartTimer > 0 )
				heartTimer--;
			else if ( distance <= 7 ) {
				Sound.play( "heart.wav" );
				heartTimer = 10 + distance * 4;   // 0.25초 ~ 1초 간격
			}
		}
		frame++;
		if ( frame % HorrorObject.STEP_FRAMES == 0 )
			step();
		player.animate();
		// 맵이 바뀐 직후면 화면을 조금씩 밝게
		if ( fade > 0 )
			fade = ( fade > 10 ) ? fade - 10 : 0;
		// 놀람 연출 시간 흐르기 (가짜 오류창이 끝나면 다음 카드로)
		String next = effect.tick();
		if ( !next.equals( "" ) )
			showCard( next );
		if ( delayFrames > 0 ) {
			delayFrames--;
			if ( delayFrames == 0 )
				effect( delayedFx );
		}
		if ( faceTimer > 0 )     faceTimer--;
		if ( ghostTimer > 0 )    ghostTimer--;
		if ( ghostCooldown > 0 ) ghostCooldown--;
		// 따라오는 발소리 : 내 발소리 조금 뒤에 한 번, 내가 멈추면 한 걸음 더
		if ( follow && ( shadow == null ) ) {
			if ( followDelay > 0 ) {
				followDelay--;
				if ( followDelay == 0 )
					Sound.play( "step2.wav" );
			}
			if ( !extraStepDone && ( frame - lastMoveFrame == 16 ) ) {
				Sound.play( "step2.wav" );
				extraStepDone = true;
			}
		}
		// 뒤돌아보면 있다 : 걷던 반대쪽으로 돌아서면 방금 지나온 칸에 그림자가 잠깐 보임
		if ( behind && ( dialog == null ) ) {
			int f = player.facing;
			boolean turnedBack = ( f != lastFacing ) && ( f / 2 == lastFacing / 2 );   // 아래↔위, 왼쪽↔오른쪽
			int[] dx = { 0, 0, -1, 1 }, dy = { 1, -1, 0, 0 };
			if ( turnedBack && ( ghostCooldown == 0 ) && player.isFloor( player.x() + dx[f], player.y() + dy[f] ) ) {
				ghostX = player.x() + dx[f];
				ghostY = player.y() + dy[f];
				ghostTimer = 8;
				ghostCooldown = 120;
				if ( !GameState.flag( "뒤에있음" ) ) {   // 깜짝 소리는 처음 한 번만
					GameState.setFlag( "뒤에있음" );
					Sound.play( "scare.wav" );
				}
			}
			lastFacing = f;
		}
	}
	// 연출 이름으로 시작 (카드 결과의 fx:이름)
	public void effect( String name ) {
		switch( name ) {
		case "silence":  Sound.stopMusic(); break;
		case "corrupt":  corruptNext = true; break;
		case "shrink":   player.dim( 160 ); Sound.play( "scare.wav" ); break;
		case "follow":   follow = true; break;
		case "nofollow": follow = false; break;
		case "behind":   behind = true; lastFacing = player.facing; break;
		default:         effect.start( name ); break;   // shake, flash, flicker, glitch, slam
		}
	}
	// 가짜 오류창 띄우기 (끝나면 card 카드로)
	public void fakeError( String card ) {
		dialog = null;
		player.stop();
		effect.startError( card );
		GameState.cards.show( GameState.frame, "map" );
		timer.start();
		requestFocus();
	}
	// 처음부터 다시 할 때 연출 상태 지우기
	public void resetEffects() {
		follow = false;
		behind = false;
		corruptNext = false;
		delayFrames = 0;
	}
	// 게임 진행 한 번 (0.15초마다) : 이동, 이벤트, 조사, 그림자
	protected void step() {
		// 대화창이나 가짜 오류창이 떠 있으면 캐릭터·그림자·이벤트 모두 멈춤
		if ( ( dialog != null ) || effect.errorRunning() ) {
			player.stop();
			return;
		}
		super.update();
		// 1. 문·계단처럼 지나가는 이벤트는 밟으면 바로 카드로
		boolean moved = ( player.x() != lastX ) || ( player.y() != lastY );
		lastX = player.x();
		lastY = player.y();
		if ( moved ) {
			steps++;
			if ( steps % 2 == 0 ) {
				Sound.play( "step.wav" );
				followDelay = 8;           // 따라오는 발소리는 0.2초 늦게
			}
			lastMoveFrame = frame;
			extraStepDone = false;
			// 2장 복도 : 위쪽 복도 창문 앞을 처음 지나가면 창문에 얼굴이 0.35초 비침
			if ( ( mapNo == 2 ) && ( player.y() == 2 ) && ( ( player.x() == 12 ) || ( player.x() == 13 ) ) && !GameState.flag( "창문얼굴" ) ) {
				GameState.setFlag( "창문얼굴" );
				faceTimer = 14;
				Sound.play( "scare.wav" );
				effect.start( "shake" );
			}
		}
		if ( moved && isStepEvent( player.eventHere() ) ) {
			String card = cardFor( player.eventHere() );
			if ( !card.equals( "" ) ) {
				showCard( card );
				return;
			}
		}
		// 2. 나머지 물건은 조사 키를 누르면 카드로 (서 있는 칸 → 바라보는 앞 칸 순서로 확인)
		if ( player.takeInvestigate() ) {
			int ev = investigateEvent();
			if ( ev != 0 ) {
				String card = cardFor( ev );
				if ( !card.equals( "" ) ) {
					showCard( card );
					return;
				}
			}
		}
		// 3. 그림자가 있으면 speed번에 1번씩 다가오고, 잡히면 즉사
		if ( shadow != null ) {
			count++;
			if ( count % speed == 0 )
				shadow.follow( player.x(), player.y() );
			if ( shadow.catches( player.x(), player.y() ) ) {
				shadow = null;
				showCard( "dead-chase" );
			}
		}
	}

	// 밟으면 바로 발동하는 이벤트 : 문, 계단, 통로, 추격 등 (나머지는 조사 키로)
	protected boolean isStepEvent( int ev ) {
		int[] steps = { 16, 24, 25, 26, 27, 28, 37, 56, 57, 58, 64, 65, 66, 77, 82, 86, 87 };
		for ( int i = 0; i < steps.length; i++ )
			if ( ev == steps[i] )
				return true;
		return false;
	}
	// 조사할 이벤트 번호 : 서 있는 칸에 조사 이벤트가 있으면 그것, 없으면 바라보는 앞 칸 (없으면 0)
	protected int investigateEvent() {
		int here = player.eventHere();
		if ( ( here != 0 ) && !isStepEvent( here ) )
			return here;
		int ahead = player.eventAhead();
		if ( ( ahead != 0 ) && !isStepEvent( ahead ) )
			return ahead;
		return 0;
	}

	// 지금 조사하면 새로운 카드가 나오는지 (! 표시용)
	protected boolean canInvestigate() {
		int ev = investigateEvent();
		if ( ev == 0 )
			return false;
		String card = cardFor( ev );
		return !card.equals( "" ) && !card.equals( "seen" );
	}

	// 이벤트 번호 → 보여줄 카드 이름 (아이템 조건은 여기에, 이바울 담당)
	protected String cardFor( int ev ) {
		// 메모를 이미 챙긴 곳은 "이미 살펴본 곳" 카드
		for ( int i = 0; i < memoEvents.length; i++ )
			if ( ( ev == memoEvents[i] ) && GameState.has( "메모" + ( i + 1 ) ) )
				return "seen";
		// 1장
		if ( ev == 11 && GameState.flag( "과방방문" ) )   return "11-empty";   // 과방에 다녀오면 자리가 비어 있음
		if ( ev == 24 && GameState.flag( "과방열림" ) )   return "24-open";
		if ( ev == 26 && !GameState.has( "손전등" ) )     return "26-dark";
		if ( ev == 35 && GameState.has( "손전등" ) )      return "seen";
		// 2장
		if ( ev == 55 && GameState.has( "셔터열쇠" ) )    return "seen";
		if ( ev == 56 && GameState.flag( "셔터열림" ) )   return "";            // 이미 열린 셔터는 그냥 지나감
		if ( ev == 56 && !GameState.has( "셔터열쇠" ) )   return "56-closed";
		// 3장
		if ( ev == 65 && !GameState.has( "지하열쇠" ) )   return "65-locked";
		if ( ev == 73 && GameState.has( "조각A" ) )       return "seen";
		if ( ev == 73 && !GameState.has( "메모6" ) )      return "73-no";      // 출석부(메모6)를 봐야 내 자리를 앎
		if ( ev == 74 && GameState.has( "지하열쇠" ) )    return "seen";
		// 4장
		if ( ev == 82 && GameState.answered )             return "seen";
		if ( ev == 83 && GameState.has( "전원" ) )        return "seen";
		if ( ev == 84 && GameState.has( "조각B" ) )       return "seen";
		if ( ev == 84 && !GameState.has( "전원" ) )       return "84-locked";
		if ( ev == 85 && GameState.has( "비상구열쇠" ) )  return "seen";
		if ( ev == 85 && !( GameState.has( "조각A" ) && GameState.has( "조각B" ) ) ) return "85-need";
		if ( ev == 86 && !GameState.has( "비상구열쇠" ) ) return "86-locked";
		// 5장
		if ( ev == 25 && GameState.has( "비상구열쇠" ) )  return "25-open";
		if ( ev == 27 )                                   // 비상구 열쇠를 들고 돌아왔을 때만, 추격 중이 아닐 때만
			return ( GameState.has( "비상구열쇠" ) && ( shadow == null ) ) ? "27" : "";
		if ( ev == 42 && GameState.has( "진실" ) )        return "seen";
		return "" + ev;
	}

	// 맵 진행 멈추기 (타이틀 화면을 띄울 때)
	public void stopTimer() {
		player.stop();
		paused = false;
		memoOpen = false;
		timer.stop();
	}
	// 카드 보여주기 : 도입·크레딧·즉사·엔딩은 전체 화면 카드로, 나머지는 맵 아래 대화창으로
	public void showCard( String name ) {
		player.stop();
		String[] question = findCard( name );
		// 소리 : 놀람·즉사는 깜짝 소리, 엔딩은 배경음을 끄고 엔딩 음, 나머지 대화는 작은 틱
		if ( name.contains( "scare" ) || name.contains( "dead-" ) )
			Sound.play( "scare.wav" );
		else if ( name.contains( "end-" ) ) {
			GameState.saveEnding( name );   // 본 엔딩을 파일에 기록 (타이틀 화면에 표시)
			GameState.deleteSave();         // 엔딩을 봤으면 이어하기 저장은 지움
			Sound.stopMusic();
			Sound.play( "ending.wav" );
		}
		else if ( !name.equals( "intro" ) )
			Sound.play( "blip.wav" );
		if ( name.contains( "dead-" ) )
			Sound.stopMusic();
		if ( name.contains( "scare" ) ) {        // 놀람 카드는 번쩍 + 흔들림
			effect.start( "flash" );
			effect.start( "shake" );
		}
		if ( name.equals( "82" ) )               // 지하 목소리 : 배경음이 뚝 끊긴 정적 속에서
			Sound.stopMusic();
		corrupt = corruptNext;                  // fx:corrupt 다음에 뜨는 대화창이면 글자 오염
		corruptNext = false;
		corruptStart = frame;
		if ( ( name.equals( "intro" ) || name.equals( "credits" ) || name.contains( "end-" ) || name.contains( "dead-" ) ) || ( question == null ) ) {
			dialog = null;
			timer.stop();
			GameState.cards.show( GameState.frame, name );
			return;
		}
		dialog = question;
		choice = 0;
		dialogTime = System.currentTimeMillis();
		if ( ( question.length > 6 ) && !question[6].equals( "" ) )
			dialogImage = new ImageIcon( imagePath + question[6] ).getImage();
		else
			dialogImage = null;
		GameState.cards.show( GameState.frame, "map" );
		timer.start();
		requestFocus();
	}
	// 카드 번호로 카드 찾기 (없으면 null)
	protected String[] findCard( String name ) {
		for ( String[] question : StoryData.questions )
			if ( question[0].equals( name ) )
				return question;
		return null;
	}
	// 대화창 항목 수 (항목 칸이 비어 있지 않은 것만)
	protected int optionCount() {
		int n = 0;
		if ( ( dialog.length > 3 ) && !dialog[2].equals( "" ) ) n++;
		if ( ( dialog.length > 5 ) && !dialog[4].equals( "" ) ) n++;
		return n;
	}
	// 대화창 항목 고르기 : 결과 처리는 질문 카드와 같은 GameState.go
	public void choose( int index ) {
		String result = ( index == 0 ) ? dialog[3] : dialog[5];
		if ( optionCount() == 0 )
			result = "map";
		dialog = null;
		GameState.go( result );
		player.stop();
	}
	// 대화창 키 : 위·아래로 항목 고르기, 스페이스·엔터로 결정
	private class DialogKey extends KeyAdapter {
		@Override
		public void keyPressed( KeyEvent e ) {
			// 메모장이 떠 있으면 : 위·아래로 메모 고르기, M·ESC·스페이스로 닫기
			if ( memoOpen ) {
				switch( e.getKeyCode() ) {
				case KeyEvent.VK_UP: case 'W': case 'w':
					memoChoice = ( memoChoice + memoEvents.length - 1 ) % memoEvents.length;
					break;
				case KeyEvent.VK_DOWN: case 'S': case 's':
					memoChoice = ( memoChoice + 1 ) % memoEvents.length;
					break;
				case KeyEvent.VK_M: case KeyEvent.VK_ESCAPE: case KeyEvent.VK_SPACE: case KeyEvent.VK_ENTER:
					memoOpen = false;
					player.stop();
					break;
				}
				repaint();
				return;
			}
			// ESC : 일시정지 메뉴 열기 / 닫기 (대화창·가짜 오류창이 떠 있을 때는 무시)
			if ( e.getKeyCode() == KeyEvent.VK_ESCAPE ) {
				if ( paused )
					closePause();
				else if ( ( dialog == null ) && !effect.errorRunning() ) {
					paused = true;
					pauseChoice = 0;
				}
				repaint();
				return;
			}
			// 일시정지 메뉴 조작 : 위·아래로 고르고 스페이스·엔터로 결정
			if ( paused ) {
				int n = pauseMenu.length;
				switch( e.getKeyCode() ) {
				case KeyEvent.VK_UP: case 'W': case 'w':
					pauseChoice = ( pauseChoice + n - 1 ) % n;
					break;
				case KeyEvent.VK_DOWN: case 'S': case 's':
					pauseChoice = ( pauseChoice + 1 ) % n;
					break;
				case KeyEvent.VK_SPACE: case KeyEvent.VK_ENTER:
					choosePause( pauseChoice );
					break;
				}
				repaint();
				return;
			}
			// M : 모은 메모 다시 보기 (대화창·가짜 오류창이 떠 있을 때는 무시)
			if ( ( e.getKeyCode() == KeyEvent.VK_M ) && ( dialog == null ) && !effect.errorRunning() ) {
				memoOpen = true;
				Sound.play( "blip.wav" );
				repaint();
				return;
			}
			// H : 지금 할 일 4초 동안 보여주기
			if ( ( e.getKeyCode() == KeyEvent.VK_H ) && ( dialog == null ) ) {
				hintText = currentGoal();
				hintTimer = 160;
				Sound.play( "blip.wav" );
				return;
			}
			if ( dialog == null )
				return;
			int n = optionCount();
			switch( e.getKeyCode() ) {
			case KeyEvent.VK_UP: case 'W': case 'w':
				if ( n > 1 ) choice = ( choice + n - 1 ) % n;
				break;
			case KeyEvent.VK_DOWN: case 'S': case 's':
				if ( n > 1 ) choice = ( choice + 1 ) % n;
				break;
			case KeyEvent.VK_SPACE: case KeyEvent.VK_ENTER:
				if ( System.currentTimeMillis() - dialogTime > 250 )
					choose( choice );
				break;
			}
			repaint();
		}
	}
	// 일시정지 메뉴 닫기 (스페이스로 고른 경우 조사 키가 눌린 것으로 남지 않게 멈춤)
	protected void closePause() {
		paused = false;
		player.stop();
	}
	// 일시정지 메뉴 항목 고르기
	public void choosePause( int index ) {
		closePause();
		if ( index == 1 )
			GameState.go( "restart" );
		else if ( index == 2 )
			GameState.go( "quit" );
	}
	// 지금 할 일 : 가진 아이템과 진행 표시를 보고 다음 목표를 알려줌
	protected String currentGoal() {
		if ( mapNo == 4 ) {
			if ( !GameState.has( "메모8" ) )  return "413호 칠판을 살펴보자.";
			if ( !GameState.has( "진실" ) )   return "교탁 위 시험지를 풀어 보자.";
			return "13번 자리에 앉아 답안지를 마주하자.";
		}
		if ( GameState.has( "비상구열쇠" ) ) {
			if ( mapNo == 8 ) return "계단으로 올라가 4층 강의실 복도 왼쪽 끝으로 가자. (비상구로 나갈 수도 있다)";
			return "4층 강의실 복도 왼쪽 끝으로 가자.";
		}
		if ( mapNo == 8 ) {
			if ( !GameState.has( "전원" ) )   return "배전반의 전선을 이어 불을 켜자. 학생증 뒷면을 떠올려 보자.";
			if ( !GameState.has( "조각B" ) )  return "전원이 들어온 철장을 열어 보자.";
			return "작업대에서 조각 두 개를 맞춰 보자.";
		}
		if ( GameState.has( "지하열쇠" ) && GameState.has( "조각A" ) )
			return "자하관 3층 복도 끝의 지하 계단으로 내려가자.";
		if ( ( mapNo == 6 ) || ( mapNo == 7 ) ) {
			if ( !GameState.has( "메모6" ) )  return "315호 교탁의 출석부를 확인하자.";
			if ( !GameState.has( "조각A" ) )  return "출석부 번호와 자리 배치표로 내 자리를 찾아 서랍을 열자.";
			return "멈춘 벽시계를 공지에 적힌 시각으로 맞춰 보자.";
		}
		if ( GameState.flag( "셔터열림" ) )   return "통로 끝 문으로 도망치자!";
		if ( GameState.has( "셔터열쇠" ) )    return "셔터를 열고 연결 통로로 가자.";
		if ( mapNo == 5 )                     return "배전함 스위치 순서를 게시판에서 찾아보자.";
		if ( GameState.has( "손전등" ) )      return "4층 복도 오른쪽 계단의 비상문으로 내려가자.";
		if ( GameState.flag( "과방열림" ) )   return "과방 사물함을 열어 보자. 게임기 화면에 힌트가 있다.";
		if ( GameState.has( "메모1" ) )       return "맨 앞줄 모니터에서 비밀번호를 알아내 4층 복도의 과방 문을 열자.";
		return "강의실을 둘러보자. 교탁 위에 뭔가 있다.";
	}
	// 그림자까지 거리 (가로 + 세로 칸 수)
	protected int shadowDistance() {
		return Math.abs( shadow.x - player.x() ) + Math.abs( shadow.y - player.y() );
	}
	// 메모 내용 : 메모를 챙길 때 본 카드의 글에서 [메모n을 챙겼다] 줄을 뺀 것 (아직 없으면 null)
	protected String memoText( int i ) {
		if ( !GameState.has( "메모" + ( i + 1 ) ) )
			return null;
		String[] card = findCard( memoEvents[i] + "-2" );
		if ( card == null )
			return "";
		String text = card[1];
		if ( text.contains( "[" ) )
			text = text.substring( 0, text.lastIndexOf( "[" ) );
		return text.trim();
	}
	// 맵으로 돌아왔을 때 다시 시작
	public void resume() {
		dialog = null;
		applyState();
		timer.start();
		requestFocus();
	}

	// 맵 번호로 맵 교체 (기본 시작 칸으로)
	public void changeMap( int no ) {
		changeMap( no, MapData.starts[no][0], MapData.starts[no][1] );
	}
	// 맵 번호로 맵 교체 (정해진 칸으로)
	public void changeMap( int no, int x, int y ) {
		player.changeMap( MapData.map( no ), MapData.event( no ), x, y, MapData.scopes[no] );
		if ( no != mapNo )
			Sound.play( "door.wav" );     // 다른 맵으로 가면 문 소리
		mapNo = no;
		Sound.loop( ( no == 8 ) ? "amb_basement.wav" : "amb_hall.wav" );   // 지하는 지하 배경음, 나머지는 건물 배경음
		fade = 255;   // 검은 화면에서 시작해서 서서히 밝아짐
		nameTimer = 110;   // 가운데에 맵 이름 2.75초
		heartTimer = 0;
		lastX = player.x();
		lastY = player.y();
		shadow = null;
		GameState.checkpoint = no;
		GameState.checkpointX = x;
		GameState.checkpointY = y;
		applyState();
		// 배전반을 고쳤으면 지하 시야가 넓어진 상태로
		if ( ( no == 8 ) && GameState.has( "전원" ) )
			setScope( 4 );
		// 8번 맵(자하관 지하)에 오면 순찰 그림자 등장 (아주 느리게)
		if ( no == 8 )
			startChase( 21, 10, 6 );
		// 맵별 연출
		if ( no == 3 )
			GameState.setFlag( "과방방문" );
		if ( ( no == 1 ) && GameState.flag( "과방방문" ) && !GameState.flag( "빈자리" ) ) {   // 과방에 다녀와서 처음 돌아오면 정적
			GameState.setFlag( "빈자리" );
			Sound.stopMusic();
		}
		if ( ( no == 5 ) && !GameState.flag( "공학관" ) ) {   // 공학관 3층 처음 오면 불 깜빡임 (화면이 밝아진 뒤)
			GameState.setFlag( "공학관" );
			delayedFx = "flicker";
			delayFrames = 30;
		}
	}
	// 진행 상황에 따라 맵 모양 바꾸기 : 413호 문이 생기고, 셔터가 열림
	protected void applyState() {
		MapData.MAP2[6][0] = GameState.has( "비상구열쇠" ) ? 20 : 1;   // 복도 왼쪽 끝 벽
		for ( int y = 3; y <= 5; y++ )
			MapData.MAP5[y][15] = GameState.flag( "셔터열림" ) ? 0 : 16;
		// 배경 그림 : 바뀐 모습이 그려진 그림(예: bg2_after.png)이 있으면 그것으로,
		//            아직 없으면 기본 배경 위에 바뀐 칸 타일을 그림
		String after = "";
		if ( ( mapNo == 1 ) && GameState.flag( "과방방문" ) )   after = "bg1_after.png";   // 엎드려 있던 형체가 사라진 강의실
		if ( ( mapNo == 2 ) && GameState.has( "비상구열쇠" ) ) after = "bg2_after.png";
		if ( ( mapNo == 5 ) && GameState.flag( "셔터열림" ) )   after = "bg5_after.png";
		if ( !after.equals( "" ) && player.hasImage( after ) )
			player.setBackground( after, false );
		else
			player.setBackground( MapData.backgrounds[mapNo], true );
	}
	// 추격 시작 : 그림자를 정해진 칸에 생성 (speed가 클수록 느림)
	public void startChase( int x, int y, int speed ) {
		shadow = new Shadow( x, y, imagePath );
		if ( speed <= 3 )
			Sound.loop( "chase.wav" );   // 빠른 추격만 추격 배경음 (지하의 느린 순찰은 그대로, 맵이 바뀌면 원래 배경음으로)
		this.speed = speed;
		count = 0;
	}
	// 시야 바꾸기 (배전반을 고치면 넓어짐)
	public void setScope( int scope ) {
		player.setScope( scope );
	}

	// 화면 출력(Override) : 맵 전체를 화면 크기에 맞게 확대해서 가운데에 그리기 (전체화면)
	@Override
	public void paint( Graphics g ) {
		int mapWidth = character.backgroundWidth(), mapHeight = character.backgroundHeight();
		// 가로·세로 중 더 작은 배율로 (삼항 연산자)
		double scaleX = (double)getWidth() / mapWidth, scaleY = (double)getHeight() / mapHeight;
		double scale = ( scaleX < scaleY ) ? scaleX : scaleY;
		// 남는 부분은 검은색
		g.setColor( Color.black );
		g.fillRect( 0, 0, getWidth(), getHeight() );
		// 확대해서 그릴 도화지 준비 : 가운데로 옮기고(흔들림 중이면 조금씩 어긋나게), 도트가 뭉개지지 않게 확대
		Graphics2D g2 = (Graphics2D)g.create();
		g2.translate( ( getWidth() - mapWidth * scale ) / 2 + effect.shakeX(), ( getHeight() - mapHeight * scale ) / 2 + effect.shakeY() );
		g2.scale( scale, scale );
		g2.setRenderingHint( RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR );
		g2.setClip( 0, 0, mapWidth, mapHeight );
		// 맵과 캐릭터를 그린 뒤 그림자 그리기
		player.paint( g2 );
		// 조사할 수 있는 물건이 있으면 머리 위에 ! (이미 살펴본 곳은 표시 안 함)
		if ( ( dialog == null ) && canInvestigate() )
			g2.drawImage( mark, player.drawX() + 8, player.drawY() + ObjectByKey.IMGSIZE - HorrorObject.PLAYER_H - 26, 24, 24, null );
		if ( shadow != null )
			shadow.paint( g2 );
		// 창문 속 얼굴 : 복도 위쪽 창문 묶음 자리(원본 그림 x 84, y 7, 크기 14 x 8)에 맞춰 확대
		if ( faceTimer > 0 ) {
			double px = mapWidth / 160.0, py = mapHeight / 90.0;
			g2.drawImage( face, (int)( 84 * px ), (int)( 7 * py ), (int)( 14 * px ), (int)( 8 * py ), null );
		}
		// 뒤돌아보면 보이는 그림자
		if ( ghostTimer > 0 )
			g2.drawImage( ghost, ghostX * ObjectByKey.IMGSIZE, ghostY * ObjectByKey.IMGSIZE, ObjectByKey.IMGSIZE, ObjectByKey.IMGSIZE, null );
		g2.dispose();
		// 추격 중 : 화면 가장자리가 붉게 두근거림 (그림자가 가까울수록 진하게)
		if ( shadow != null )
			paintDanger( g );
		// 맵이 바뀐 직후 : 검은 막을 덮었다가 점점 걷기
		if ( fade > 0 ) {
			g.setColor( new Color( 0, 0, 0, fade ) );
			g.fillRect( 0, 0, getWidth(), getHeight() );
		}
		// 맵 이름 : 들어오고 잠깐 뒤에 나타났다가 서서히 사라짐
		if ( ( nameTimer > 0 ) && ( dialog == null ) )
			paintMapName( g );
		// 화면 왼쪽 위 : 지금 장소, 메모 수, 가진 아이템
		String bag = "";
		for ( String item : GameState.items )
			if ( !item.contains( "메모" ) )
				bag += "  " + item;
		String info = MapData.names[mapNo] + "    메모 " + GameState.memoCount() + "/8" + ( bag.equals( "" ) ? "" : "    가방:" + bag );
		g.setFont( new Font( "굴림", Font.BOLD, 22 ) );
		g.setColor( Color.black );
		g.drawString( info, 22, 36 );
		g.setColor( new Color( 220, 220, 230 ) );
		g.drawString( info, 20, 34 );
		// 대화창 그리기
		if ( dialog != null )
			paintDialog( g );
		// 깜빡임, 가짜 오류창, 글리치, 번쩍임은 가장 위에
		effect.paint( g, getWidth(), getHeight() );
		// H키 할 일 힌트
		if ( hintTimer > 0 )
			paintHint( g );
		// M키 메모장
		if ( memoOpen )
			paintMemo( g );
		// ESC 일시정지 메뉴
		if ( paused )
			paintPause( g );
	}
	// 추격 연출 : 화면 네 가장자리에서 안쪽으로 옅어지는 붉은 띠
	protected void paintDanger( Graphics g ) {
		int distance = shadowDistance();
		double close = ( speed <= 3 ) ? 1.0 : Math.max( 0, 1 - distance / 8.0 );   // 빠른 추격은 항상, 느린 순찰은 가까울 때만
		if ( close <= 0 )
			return;
		double beat = 0.6 + 0.4 * Math.abs( Math.sin( frame * Math.PI / ( 8 + distance ) ) );   // 두근거리는 세기
		int alpha = (int)( 150 * close * beat );
		int band = Math.min( getWidth(), getHeight() ) / 5;
		Graphics2D g2 = (Graphics2D)g;
		Color red = new Color( 170, 0, 10, alpha ), clear = new Color( 170, 0, 10, 0 );
		g2.setPaint( new GradientPaint( 0, 0, red, 0, band, clear ) );
		g2.fillRect( 0, 0, getWidth(), band );
		g2.setPaint( new GradientPaint( 0, getHeight(), red, 0, getHeight() - band, clear ) );
		g2.fillRect( 0, getHeight() - band, getWidth(), band );
		g2.setPaint( new GradientPaint( 0, 0, red, band, 0, clear ) );
		g2.fillRect( 0, 0, band, getHeight() );
		g2.setPaint( new GradientPaint( getWidth(), 0, red, getWidth() - band, 0, clear ) );
		g2.fillRect( getWidth() - band, 0, band, getHeight() );
	}
	// 맵 이름 : 처음 0.5초는 기다렸다가(검은 화면이 걷히는 동안) 나타나고, 마지막 1초 동안 사라짐
	protected void paintMapName( Graphics g ) {
		int shown = 110 - nameTimer;
		if ( shown < 20 )
			return;
		int alpha = ( nameTimer < 40 ) ? nameTimer * 255 / 40 : Math.min( 255, ( shown - 20 ) * 255 / 15 );
		int fontSize = getHeight() / 18;
		g.setFont( new Font( "굴림", Font.BOLD, fontSize ) );
		String name = MapData.names[mapNo];
		int w = g.getFontMetrics().stringWidth( name );
		int x = ( getWidth() - w ) / 2, y = getHeight() * 2 / 5;
		g.setColor( new Color( 0, 0, 0, alpha * 3 / 4 ) );
		g.drawString( name, x + 3, y + 3 );
		g.setColor( new Color( 225, 225, 235, alpha ) );
		g.drawString( name, x, y );
		g.fillRect( x, y + fontSize / 3, w, 2 );
	}
	// 메모장 : 왼쪽에 메모 목록(못 찾은 건 ???), 오른쪽에 고른 메모 내용
	protected void paintMemo( Graphics g ) {
		g.setColor( new Color( 0, 0, 0, 180 ) );
		g.fillRect( 0, 0, getWidth(), getHeight() );
		int fontSize = getHeight() / 38;
		int w = getWidth() * 7 / 10, h = fontSize * 24;
		int x = ( getWidth() - w ) / 2, y = ( getHeight() - h ) / 2;
		g.setColor( new Color( 8, 8, 14, 245 ) );
		g.fillRect( x, y, w, h );
		g.setColor( new Color( 230, 230, 236 ) );
		g.drawRect( x, y, w, h );
		g.drawRect( x + 4, y + 4, w - 8, h - 8 );
		g.setFont( new Font( "굴림", Font.BOLD, fontSize ) );
		g.drawString( "메모장   " + GameState.memoCount() + " / 8", x + fontSize * 2, y + fontSize * 2 );
		g.setColor( new Color( 120, 120, 130 ) );
		g.drawString( "↑↓ 고르기    M 닫기", x + w - fontSize * 11, y + fontSize * 2 );
		// 왼쪽 목록
		int listX = x + fontSize * 2, divider = x + fontSize * 10;
		g.drawLine( divider, y + fontSize * 3, divider, y + h - fontSize * 2 );
		for ( int i = 0; i < memoEvents.length; i++ ) {
			boolean got = GameState.has( "메모" + ( i + 1 ) );
			g.setColor( ( i == memoChoice ) ? new Color( 250, 210, 90 ) : ( got ? new Color( 200, 200, 210 ) : new Color( 90, 90, 100 ) ) );
			g.drawString( ( ( i == memoChoice ) ? "▶ " : "   " ) + ( got ? "메모" + ( i + 1 ) : "???" ), listX, y + fontSize * ( 5 + i * 2 ) );
		}
		// 오른쪽 내용 (긴 줄은 잘라서 여러 줄로)
		String text = memoText( memoChoice );
		if ( text == null )
			text = "아직 찾지 못한 메모다.";
		int textX = divider + fontSize * 2, maxWidth = x + w - fontSize * 2 - textX, textY = y + fontSize * 5;
		g.setColor( Color.white );
		FontMetrics fm = g.getFontMetrics();
		for ( String line : text.split( "\n" ) ) {
			String rest = line;
			do {
				int cut = rest.length();
				while ( ( cut > 1 ) && ( fm.stringWidth( rest.substring( 0, cut ) ) > maxWidth ) )
					cut--;
				g.drawString( rest.substring( 0, cut ), textX, textY );
				rest = rest.substring( cut );
				textY += fontSize + 12;
			} while ( rest.length() > 0 );
		}
	}
	// 화면 위쪽 가운데 : 지금 할 일
	protected void paintHint( Graphics g ) {
		int fontSize = getHeight() / 42;
		g.setFont( new Font( "굴림", Font.BOLD, fontSize ) );
		String text = "지금 할 일 :  " + hintText;
		int w = g.getFontMetrics().stringWidth( text ) + fontSize * 3, h = fontSize * 2 + 10;
		int x = ( getWidth() - w ) / 2, y = getHeight() / 14;
		g.setColor( new Color( 8, 8, 14, 225 ) );
		g.fillRect( x, y, w, h );
		g.setColor( new Color( 250, 210, 90 ) );
		g.drawRect( x, y, w, h );
		g.drawString( text, x + fontSize * 3 / 2, y + fontSize + fontSize / 2 + 4 );
	}
	// 화면 가운데 : 일시정지 메뉴 (▶ 가 고른 항목)
	protected void paintPause( Graphics g ) {
		g.setColor( new Color( 0, 0, 0, 170 ) );
		g.fillRect( 0, 0, getWidth(), getHeight() );
		int fontSize = getHeight() / 32;
		int w = getWidth() / 3, h = fontSize * ( pauseMenu.length * 2 + 4 );
		int x = ( getWidth() - w ) / 2, y = ( getHeight() - h ) / 2;
		g.setColor( new Color( 8, 8, 14, 240 ) );
		g.fillRect( x, y, w, h );
		g.setColor( new Color( 230, 230, 236 ) );
		g.drawRect( x, y, w, h );
		g.drawRect( x + 4, y + 4, w - 8, h - 8 );
		g.setFont( new Font( "굴림", Font.BOLD, fontSize ) );
		g.drawString( "일시정지", x + fontSize * 2, y + fontSize * 2 );
		for ( int i = 0; i < pauseMenu.length; i++ ) {
			g.setColor( ( i == pauseChoice ) ? new Color( 250, 210, 90 ) : new Color( 170, 170, 180 ) );
			g.drawString( ( ( i == pauseChoice ) ? "▶ " : "   " ) + pauseMenu[i], x + fontSize * 2, y + fontSize * ( 4 + i * 2 ) );
		}
	}
	// 맵 아래 대화창 : 그림(있으면) → 검은 상자 안에 질문과 항목 (▶ 가 고른 항목)
	protected void paintDialog( Graphics g ) {
		int fontSize = getHeight() / 40;
		String[] lines = dialog[1].split( "\n" );
		int n = optionCount();
		int boxW = getWidth() * 84 / 100, boxX = ( getWidth() - boxW ) / 2;
		int boxH = fontSize * 2 + lines.length * ( fontSize + 12 ) + n * ( fontSize + 16 ) + fontSize / 2;
		int boxY = getHeight() - boxH - getHeight() / 25;
		// 그림 : 상자 위 가운데 (도트가 뭉개지지 않게 확대)
		if ( dialogImage != null ) {
			int imgH = getHeight() / 3, imgW = imgH * 2;
			Graphics2D g2 = (Graphics2D)g.create();
			g2.setRenderingHint( RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR );
			g2.drawImage( dialogImage, ( getWidth() - imgW ) / 2, boxY - imgH - fontSize, imgW, imgH, null );
			g2.setColor( new Color( 230, 230, 236 ) );
			g2.drawRect( ( getWidth() - imgW ) / 2 - 3, boxY - imgH - fontSize - 3, imgW + 5, imgH + 5 );
			g2.dispose();
		}
		// 상자
		g.setColor( new Color( 8, 8, 14, 235 ) );
		g.fillRect( boxX, boxY, boxW, boxH );
		g.setColor( new Color( 230, 230, 236 ) );
		g.drawRect( boxX, boxY, boxW, boxH );
		g.drawRect( boxX + 4, boxY + 4, boxW - 8, boxH - 8 );
		// 질문
		g.setFont( new Font( "굴림", Font.BOLD, fontSize ) );
		int y = boxY + fontSize * 2;
		int index = 0;                                       // 지금까지 그린 글자 수 (오염 순서용)
		int corrupted = corrupt ? ( frame - corruptStart ) / 2 : 0;   // 0.05초마다 한 글자씩 오염
		Random order = new Random( 413 );                    // 오염되는 순서는 매번 같게
		for ( String line : lines ) {
			if ( !corrupt ) {
				g.setColor( Color.white );
				g.drawString( line, boxX + fontSize * 2, y );
			}
			else {
				// 글자를 하나씩 그리면서, 순서가 된 글자는 빨간 "나가지마"로 바꾸고 떨리게
				int x = boxX + fontSize * 2;
				for ( int i = 0; i < line.length(); i++ ) {
					String ch = line.substring( i, i + 1 );
					boolean bad = order.nextInt( 60 ) < corrupted;
					if ( bad ) {
						ch = "나가지마".substring( index % 4, index % 4 + 1 );
						g.setColor( new Color( 220, 30, 40 ) );
						g.drawString( ch, x + effect.random.nextInt( 5 ) - 2, y + effect.random.nextInt( 5 ) - 2 );
					}
					else {
						g.setColor( Color.white );
						g.drawString( ch, x, y );
					}
					x += g.getFontMetrics().stringWidth( ch );
					index++;
				}
			}
			y += fontSize + 12;
		}
		// 항목
		String[] options = { dialog[2], ( dialog.length > 4 ) ? dialog[4] : "" };
		y += fontSize / 2;
		for ( int i = 0; i < n; i++ ) {
			g.setColor( ( i == choice ) ? new Color( 250, 210, 90 ) : new Color( 170, 170, 180 ) );
			g.drawString( ( ( i == choice ) ? "▶ " : "   " ) + options[i], boxX + fontSize * 3, y );
			y += fontSize + 16;
		}
	}
}
