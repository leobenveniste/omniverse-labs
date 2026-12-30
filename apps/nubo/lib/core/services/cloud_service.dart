import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:flutter/foundation.dart';
import 'package:google_sign_in/google_sign_in.dart';

class CloudUser {
  const CloudUser({
    required this.uid,
    required this.displayName,
    this.photoUrl,
    this.isSandbox = false,
    this.isGuest = false,
  });

  final String uid;
  final String displayName;
  final String? photoUrl;
  final bool isSandbox;
  final bool isGuest;
}

class LeaderboardEntry {
  const LeaderboardEntry({
    required this.uid,
    required this.displayName,
    required this.score,
    required this.skinId,
    required this.hatId,
    this.photoUrl,
  });

  final String uid;
  final String displayName;
  final int score;
  final String skinId;
  final String hatId;
  final String? photoUrl;
}

/// Manages Google Sign-In, Firebase Auth, Cloud Firestore sync, and Leaderboards.
/// Automatically falls back to a local cloud sandbox if `google-services.json`
/// has not yet been connected so development and UI testing work immediately.
class CloudService {
  static const String _webClientId =
      '489659404249-3l1khf0sgntlqsds8a58jv4d220hmq02.apps.googleusercontent.com';

  bool _firebaseReady = false;
  bool get isFirebaseReady => _firebaseReady;

  GoogleSignIn _createGoogleSignIn() => GoogleSignIn(
        scopes: const ['email', 'profile'],
        serverClientId: _webClientId,
      );

  Future<void> initialize() async {
    try {
      await Firebase.initializeApp();
      FirebaseFirestore.instance.settings =
          const Settings(persistenceEnabled: true);
      _firebaseReady = true;
    } catch (e) {
      _firebaseReady = false;
      debugPrint('Nubo CloudService: Running in local sandbox mode ($e)');
    }
  }

  CloudUser? get currentUser {
    if (!_firebaseReady) return null;
    final user = FirebaseAuth.instance.currentUser;
    if (user == null) return null;
    return CloudUser(
      uid: user.uid,
      displayName: user.displayName ?? 'Cloud Friend',
      photoUrl: user.photoURL,
    );
  }

  Future<CloudUser> signInWithGoogle() async {
    if (!_firebaseReady) {
      await Future<void>.delayed(const Duration(milliseconds: 350));
      return const CloudUser(
        uid: 'sandbox_local_user',
        displayName: 'Cozy Traveler',
        isSandbox: true,
      );
    }

    try {
      final googleUser = await _createGoogleSignIn().signIn();
      if (googleUser == null) {
        throw Exception('Google sign-in cancelled');
      }
      final googleAuth = await googleUser.authentication;
      final cred = GoogleAuthProvider.credential(
        accessToken: googleAuth.accessToken,
        idToken: googleAuth.idToken,
      );
      final userCred = await FirebaseAuth.instance.signInWithCredential(cred);
      final user = userCred.user!;
      return CloudUser(
        uid: user.uid,
        displayName: user.displayName ?? 'Cloud Friend',
        photoUrl: user.photoURL,
      );
    } catch (e) {
      if (e.toString().contains('cancelled')) rethrow;
      debugPrint(
        'Nubo CloudService: GoogleSignIn failed ($e), falling back to Firebase Auth OAuth',
      );
      final provider = GoogleAuthProvider()
        ..addScope('email')
        ..addScope('profile');
      final userCred = await FirebaseAuth.instance.signInWithProvider(provider);
      final user = userCred.user!;
      return CloudUser(
        uid: user.uid,
        displayName: user.displayName ?? 'Cloud Friend',
        photoUrl: user.photoURL,
      );
    }
  }

  Future<void> signOut() async {
    if (!_firebaseReady) return;
    await _createGoogleSignIn().signOut();
    await FirebaseAuth.instance.signOut();
  }

  Future<void> deleteAccount(String uid) async {
    if (!_firebaseReady) return;
    final db = FirebaseFirestore.instance;
    await db.collection('users').doc(uid).delete();
    for (final gameId in const ['snack_drop', 'sky_hop', 'match_rush']) {
      await db
          .collection('leaderboards')
          .doc(gameId)
          .collection('scores')
          .doc(uid)
          .delete();
    }
    await FirebaseAuth.instance.currentUser?.delete();
  }

  Future<Map<String, dynamic>?> fetchUserDoc(String uid) async {
    if (!_firebaseReady) return null;
    final snap =
        await FirebaseFirestore.instance.collection('users').doc(uid).get();
    return snap.data();
  }

  Future<void> saveUserDoc(String uid, Map<String, dynamic> data) async {
    if (!_firebaseReady) return;
    await FirebaseFirestore.instance
        .collection('users')
        .doc(uid)
        .set(data, SetOptions(merge: true));
  }

  Future<void> submitLeaderboardScore({
    required String gameId,
    required CloudUser user,
    required int score,
    required String skinId,
    required String hatId,
  }) async {
    if (!_firebaseReady) return;
    final ref = FirebaseFirestore.instance
        .collection('leaderboards')
        .doc(gameId)
        .collection('scores')
        .doc(user.uid);
    final existing = await ref.get();
    final prevScore = (existing.data()?['score'] as num?)?.toInt() ?? -1;
    if (score >= prevScore) {
      await ref.set({
        'displayName': user.displayName,
        'photoUrl': user.photoUrl,
        'skinId': skinId,
        'hatId': hatId,
        'score': score,
        'updatedAt': FieldValue.serverTimestamp(),
      });
    }
  }

  Future<List<LeaderboardEntry>> fetchLeaderboard(String gameId) async {
    if (!_firebaseReady) {
      return const [
        LeaderboardEntry(
          uid: 'demo_1',
          displayName: 'MochiSky',
          score: 420,
          skinId: 'skin_golden',
          hatId: 'hat_crown',
        ),
        LeaderboardEntry(
          uid: 'demo_2',
          displayName: 'LunaPuff',
          score: 315,
          skinId: 'skin_cotton',
          hatId: 'hat_beret',
        ),
        LeaderboardEntry(
          uid: 'demo_3',
          displayName: 'BobaCloud',
          score: 260,
          skinId: 'skin_matcha',
          hatId: 'hat_frog',
        ),
        LeaderboardEntry(
          uid: 'demo_4',
          displayName: 'SleepyPip',
          score: 185,
          skinId: 'skin_storm',
          hatId: 'hat_wizard',
        ),
      ];
    }

    final snap = await FirebaseFirestore.instance
        .collection('leaderboards')
        .doc(gameId)
        .collection('scores')
        .orderBy('score', descending: true)
        .limit(30)
        .get();
    return snap.docs.map((doc) {
      final d = doc.data();
      return LeaderboardEntry(
        uid: doc.id,
        displayName: (d['displayName'] as String?) ?? 'Cloud',
        score: (d['score'] as num?)?.toInt() ?? 0,
        skinId: (d['skinId'] as String?) ?? 'skin_classic',
        hatId: (d['hatId'] as String?) ?? 'hat_none',
        photoUrl: d['photoUrl'] as String?,
      );
    }).toList();
  }
}
