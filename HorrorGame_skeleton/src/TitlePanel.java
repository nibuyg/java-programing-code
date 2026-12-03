import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import javax.swing.*;
// 타이틀 화면 : 제목 그림, 모은 엔딩 기록, 시작하기·게임 종료 버튼 (QuestionPanel과 같은 꾸미기 방식)
public class TitlePanel extends JPanel
{
	private JLabel record;              // 모은 엔딩 표시
	private JButton start, load, quit;

	public TitlePanel() {
		setLayout( new BorderLayout() );
		setBackground( Color.black );
		add( space( 200, 40 ), BorderLayout.NORTH );
		add( space( 200, 40 ), BorderLayout.SOUTH );
		add( space( 300, 40 ), BorderLayout.WEST );
		add( space( 300, 40 ), BorderLayout.EAST );
		// 가운데 : 위에 제목 그림, 가운데 엔딩 기록, 아래 버튼 (BorderLayout)
		JPanel center = new JPanel( new BorderLayout() );
		center.setBackground( Color.black );
		add( center, BorderLayout.CENTER );
		// 제목 그림 (도트가 뭉개지지 않게 확대)
		ImageIcon icon = new ImageIcon( new ImageIcon( "image/title.png" ).getImage().getScaledInstance( 800, 400, Image.SCALE_REPLICATE ) );
		center.add( new JLabel( icon ), BorderLayout.NORTH );
		// 엔딩 기록
		record = new JLabel( "", JLabel.CENTER );
		record.setFont( new Font( "굴림", Font.BOLD, 24 ) );
		record.setForeground( new Color( 200, 200, 210 ) );
		center.add( record, BorderLayout.CENTER );
		// 버튼 : 시작하기, 이어하기, 게임 종료 (가운데에 작게 모으기)
		JPanel buttons = new JPanel( new GridLayout( 3, 1, 0, 14 ) );
		buttons.setBackground( Color.black );
		buttons.setPreferredSize( new Dimension( 420, 210 ) );
		JPanel bottom = new JPanel( new FlowLayout() );
		bottom.setBackground( Color.black );
		bottom.add( buttons );
		center.add( bottom, BorderLayout.SOUTH );
		ClickListener click = new ClickListener();
		start = makeButton( buttons, "시작하기", click );
		load = makeButton( buttons, "이어하기", click );
		quit = makeButton( buttons, "게임 종료", click );
		refresh();
	}
	// 여백용 빈 칸
	private JLabel space( int width, int height ) {
		JLabel label = new JLabel();
		label.setPreferredSize( new Dimension( width, height ) );
		return label;
	}
	// 검은 바탕 흰 글씨 버튼
	private JButton makeButton( JPanel panel, String text, ClickListener click ) {
		JButton button = new JButton( text );
		button.setFont( new Font( "굴림", Font.BOLD, 28 ) );
		button.setBackground( Color.black );
		button.setForeground( Color.white );
		button.setFocusPainted( false );
		button.setBorder( BorderFactory.createLineBorder( new Color( 120, 120, 130 ), 2 ) );
		button.addActionListener( click );
		panel.add( button );
		return button;
	}
	// 엔딩 기록을 파일에서 다시 읽어 표시 (본 엔딩은 이름, 못 본 엔딩은 ???)
	public void refresh() {
		ArrayList<String> seen = GameState.loadEndings();
		int count = 0;
		String names = "";
		for ( int i = 0; i < GameState.endingCards.length; i++ ) {
			boolean got = seen.contains( GameState.endingCards[i] );
			if ( got )
				count++;
			names += ( i == 0 ? "" : "  ·  " ) + ( got ? GameState.endingNames[i] : "???" );
		}
		load.setEnabled( GameState.hasSave() );   // 저장 파일이 있을 때만 이어하기
		record.setText( "<html><center>모은 엔딩 " + count + " / " + GameState.endingCards.length + "<br>" + names + "</center></html>" );
	}
	// 시작하기 버튼에 키보드 초점 (스페이스·엔터로 바로 시작)
	public void focusStart() {
		start.requestFocusInWindow();
	}
	// 버튼 클릭 : 시작하기는 처음부터 도입 카드로, 이어하기는 저장한 맵으로, 게임 종료는 끝내기
	private class ClickListener implements ActionListener {
		@Override
		public void actionPerformed( ActionEvent event ) {
			if ( event.getSource() == start )
				GameState.newGame();
			else if ( event.getSource() == load ) {
				if ( !GameState.loadGame() )
					refresh();
			}
			else if ( event.getSource() == quit )
				System.exit( 0 );
		}
	}
}
