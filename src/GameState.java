import java.awt.*;
import java.io.*;
import java.util.ArrayList;
// 게임 전체에서 함께 쓰는 정보 (모든 클래스가 GameState.이름 으로 사용)
public class GameState
{
	public static ArrayList<String> items = new ArrayList<String>();  // 아이템 가방 (메모, 손전등, 열쇠 ...)
	public static ArrayList<String> flags = new ArrayList<String>();  // 진행 표시 (과방열림, 셔터열림 ...) 화면에 안 보임
	public static boolean answered = false;  // 지하 목소리에 대답했는지
	public static int checkpoint = 1, checkpointX = 14, checkpointY = 10;  // 즉사하면 다시 시작할 맵과 칸
	public static HorrorPanel mapPanel;      // 맵 화면
	public static Container frame;           // 카드들이 쌓인 프레임
	public static CardLayout cards;          // 카드 넘기기 담당
	public static TitlePanel titlePanel;     // 타이틀 화면

	// ===== 엔딩 기록 (17장 파일입출력 응용 : 본 엔딩 카드 이름을 한 줄씩 저장) =====
	public static final String recordFile = "ending_record.txt";
	public static final String[] endingCards = { "end-true", "end-normal", "end-voice", "end-name", "end-escape", "end-dream" };
	public static final String[] endingNames = { "진 엔딩", "노말 엔딩", "배드 : 같이 시험 보자", "배드 : 413호의 학생", "탈출 엔딩", "히든 엔딩" };

	// 파일에서 본 엔딩 목록 읽기 (파일이 없으면 빈 목록)
	public static ArrayList<String> loadEndings() {
		ArrayList<String> seen = new ArrayList<String>();
		try {
			BufferedReader in = new BufferedReader( new FileReader( recordFile ) );
			for ( String line = null; ( line = in.readLine() ) != null; )
				if ( !line.trim().equals( "" ) && !seen.contains( line.trim() ) )
					seen.add( line.trim() );
			in.close();
		} catch ( Exception e ) {
			// 처음 실행이면 파일이 없음 : 빈 목록 그대로
		}
		return seen;
	}
	// 처음 본 엔딩이면 파일 끝에 한 줄 추가
	public static void saveEnding( String card ) {
		if ( loadEndings().contains( card ) )
			return;
		try {
			PrintWriter out = new PrintWriter( new FileWriter( recordFile, true ) );
			out.println( card );
			out.close();
		} catch ( Exception e ) {
			e.printStackTrace();
		}
	}
	// ===== 이어하기 저장 (17장 파일입출력 응용 : 맵으로 돌아올 때마다 자동 저장) =====
	// 1줄 : 다시 시작할 맵 번호와 칸   2줄 : 아이템   3줄 : 진행 표시   4줄 : 목소리에 대답했는지
	public static final String saveFile = "save.txt";

	public static void saveGame() {
		try {
			PrintWriter out = new PrintWriter( new FileWriter( saveFile ) );
			out.println( checkpoint + " " + checkpointX + " " + checkpointY );
			out.println( String.join( ",", items ) );
			out.println( String.join( ",", flags ) );
			out.println( answered );
			out.close();
		} catch ( Exception e ) {
			e.printStackTrace();
		}
	}
	// 저장 파일이 있는지 (타이틀의 이어하기 버튼)
	public static boolean hasSave() {
		return new File( saveFile ).exists();
	}
	// 엔딩을 보면 저장 파일 지우기
	public static void deleteSave() {
		new File( saveFile ).delete();
	}
	// 저장 파일 읽어서 그 맵에서 이어하기 (실패하면 false)
	public static boolean loadGame() {
		try {
			BufferedReader in = new BufferedReader( new FileReader( saveFile ) );
			String[] place = in.readLine().trim().split( " " );
			String itemLine = in.readLine(), flagLine = in.readLine(), answerLine = in.readLine();
			in.close();
			reset();
			for ( String item : itemLine.split( "," ) )
				if ( !item.trim().equals( "" ) )
					add( item.trim() );
			for ( String name : flagLine.split( "," ) )
				if ( !name.trim().equals( "" ) )
					setFlag( name.trim() );
			answered = ( answerLine != null ) && answerLine.trim().equals( "true" );
			mapPanel.resetEffects();
			mapPanel.changeMap( Integer.parseInt( place[0] ), Integer.parseInt( place[1] ), Integer.parseInt( place[2] ) );
			backToMap();
			return true;
		} catch ( Exception e ) {
			return false;   // 파일이 없거나 망가졌으면 이어하기 실패
		}
	}
	// 새로 시작 : 모두 비우고 1번 맵에서 도입 카드
	public static void newGame() {
		reset();
		mapPanel.resetEffects();
		mapPanel.changeMap( 1 );
		mapPanel.setScope( 0 );
		mapPanel.showCard( "intro" );
	}
	// 타이틀 화면 보여주기 (엔딩 기록을 새로 읽어서 표시)
	public static void showTitle() {
		mapPanel.stopTimer();
		titlePanel.refresh();
		cards.show( frame, "title" );
		titlePanel.focusStart();
	}

	// 아이템을 가지고 있는지 확인
	public static boolean has( String item ) {
		return items.contains( item );
	}
	// 아이템을 가방에 넣기 (이미 있으면 넣지 않음)
	public static void add( String item ) {
		if ( !has( item ) )
			items.add( item );
	}
	// 진행 표시 확인과 설정
	public static boolean flag( String name ) {
		return flags.contains( name );
	}
	public static void setFlag( String name ) {
		if ( !flag( name ) )
			flags.add( name );
	}
	// 모은 메모 수 세기
	public static int memoCount() {
		int count = 0;
		for ( String item : items )
			if ( item.contains( "메모" ) )
				count++;
		return count;
	}
	// 처음부터 다시 하기 : 모은 것 모두 비우기
	public static void reset() {
		items.clear();
		flags.clear();
		answered = false;
	}
	// 맵 화면으로 돌아가기
	public static void backToMap() {
		cards.show( frame, "map" );
		mapPanel.resume();
	}
	// 선택지 결과 처리 (질문 카드와 맵 위 대화창이 함께 씀) : 결과는 ; 으로 여러 개를 이어 쓸 수 있음 (예: "flag:셔터열림;chase:9,7,3")
	// map, get:아이템, flag:표시, go:맵번호, go:맵번호@x,y, chase:x,y,속도, answer, power, ending, retry, restart, quit, 카드번호
	public static void go( String result ) {
		boolean toMap = false;
		for ( String action : result.split( ";" ) ) {
			if ( action.equals( "map" ) ) {
				toMap = true;
			}
			else if ( action.contains( "get:" ) ) {
				add( action.substring( 4 ) );
				Sound.play( "item.wav" );
				toMap = true;
			}
			else if ( action.contains( "flag:" ) ) {
				setFlag( action.substring( 5 ) );
				toMap = true;
			}
			else if ( action.contains( "go:" ) ) {
				String[] place = action.substring( 3 ).split( "@" );
				int no = Integer.parseInt( place[0] );
				if ( place.length == 1 )
					mapPanel.changeMap( no );
				else {
					String[] xy = place[1].split( "," );
					mapPanel.changeMap( no, Integer.parseInt( xy[0] ), Integer.parseInt( xy[1] ) );
				}
				toMap = true;
			}
			else if ( action.contains( "chase:" ) ) {
				String[] xys = action.substring( 6 ).split( "," );
				mapPanel.startChase( Integer.parseInt( xys[0] ), Integer.parseInt( xys[1] ), Integer.parseInt( xys[2] ) );
				toMap = true;
			}
			else if ( action.contains( "fx:" ) ) {        // 놀람 연출 (fx:shake, fx:glitch ...)
				mapPanel.effect( action.substring( 3 ) );
			}
			else if ( action.contains( "error:" ) ) {     // 가짜 오류창 뒤에 카드
				mapPanel.fakeError( action.substring( 6 ) );
				return;
			}
			else if ( action.equals( "answer" ) ) {
				answered = true;
				toMap = true;
			}
			else if ( action.equals( "power" ) ) {
				add( "전원" );
				mapPanel.setScope( 4 );
				toMap = true;
			}
			else if ( action.equals( "ending" ) ) {
				if ( answered )
					mapPanel.showCard( "end-voice" );
				else if ( ( memoCount() == 8 ) && has( "진실" ) )
					mapPanel.showCard( "end-true" );
				else
					mapPanel.showCard( "end-normal" );
				return;
			}
			else if ( action.equals( "retry" ) ) {
				mapPanel.changeMap( checkpoint, checkpointX, checkpointY );
				toMap = true;
			}
			else if ( action.equals( "restart" ) ) {
				reset();
				mapPanel.resetEffects();
				mapPanel.changeMap( 1 );
				mapPanel.setScope( 0 );
				showTitle();                       // 처음부터 : 타이틀 화면으로
				return;
			}
			else if ( action.equals( "quit" ) ) {
				System.exit( 0 );
			}
			else {
				mapPanel.showCard( action );
				return;
			}
		}
		if ( toMap ) {
			backToMap();
			saveGame();     // 맵으로 돌아올 때마다 자동 저장
		}
	}
}
