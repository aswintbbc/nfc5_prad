import 'package:flutter/material.dart';
import 'nfc_mailbox_service.dart';

void main() {
  runApp(const MyApp());
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return const MaterialApp(home: MailboxDemoPage());
  }
}

class MailboxDemoPage extends StatefulWidget {
  const MailboxDemoPage({super.key});
  @override
  State<MailboxDemoPage> createState() => _MailboxDemoPageState();
}

class _MailboxDemoPageState extends State<MailboxDemoPage> {
  String status = 'Tap ST25DV tag';

  @override
  void initState() {
    super.initState();

    NfcMailboxService.instance.mailboxStream.listen((result) {
      setState(() {
        status = 'Received: ${result.received}';
      });
    });

    NfcMailboxService.instance.errorStream.listen((error) {
      setState(() {
        status = 'Error: $error';
      });
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('ST25DV Mailbox')),
      body: Center(
        child: Text(
          status,
          style: const TextStyle(fontSize: 18),
          textAlign: TextAlign.center,
        ),
      ),
    );
  }
}
