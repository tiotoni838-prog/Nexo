import 'package:flutter_test/flutter_test.dart';
import 'package:nexo_red/main.dart';

void main() {
  testWidgets('shows the NEXO RED starter interface', (tester) async {
    await tester.pumpWidget(const NexoRedApp());
    expect(find.text('NEXO RED'), findsOneWidget);
    expect(find.text('Tus conversaciones'), findsOneWidget);
  });
}
