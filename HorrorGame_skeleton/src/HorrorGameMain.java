import java.awt.*;
import javax.swing.*;

public class HorrorGameMain
{
	public static void main( String[] args )
	{
		final String imagePath = "image/";
		// 프레임에 카드 배치 준비 (1405 열쇠찾기와 같은 방식)
		JFrame frame = new JFrame( "밤의 캠퍼스" );
		CardLayout cards = new CardLayout();
		frame.setLayout( cards );
		GameState.frame = frame.getContentPane();
		GameState.cards = cards;
		// 맵 카드 : 1번 맵에서 시작 (1501 탑뷰와 같은 방식)
		HorrorPanel panel = new HorrorPanel( new HorrorObject( MapData.map( 1 ), MapData.event( 1 ), MapData.starts[1][0], MapData.starts[1][1], imagePath ), imagePath );
		panel.changeMap( 1 );   // 1번 맵 배경 그림과 시작 칸 설정
		GameState.mapPanel = panel;
		frame.add( panel, "map" );
		// 타이틀 화면 카드
		GameState.titlePanel = new TitlePanel();
		frame.add( GameState.titlePanel, "title" );
		// 질문 카드들
		for ( String[] question : StoryData.questions )
			frame.add( new QuestionPanel( frame.getContentPane(), cards, question ), question[0] );
		frame.setDefaultCloseOperation( JFrame.EXIT_ON_CLOSE );
		// 전체화면 : 창 테두리를 없애고 화면에 꽉 채우기 (ESC는 일시정지 메뉴)
		frame.getContentPane().setBackground( Color.black );
		frame.setUndecorated( true );
		frame.setExtendedState( JFrame.MAXIMIZED_BOTH );
		frame.setVisible( true );
		// 시작하면 타이틀 화면부터
		GameState.showTitle();
	}
}
