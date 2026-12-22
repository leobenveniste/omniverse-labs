class InstagramUtils {
  static const String vueloControladoUrl =
      'https://www.instagram.com/vuelocontrolado/';
  static const String vueloControladoHandle = '@vuelocontrolado';

  /// Limpia cualquier entrada (ej: '@usuario', 'usuario', 'https://instagram.com/usuario/?igsh=123')
  /// y devuelve el handle limpio sin arroba.
  static String cleanHandle(String? input) {
    if (input == null) return '';
    String clean = input.trim();
    if (clean.isEmpty) return '';

    // Si contiene URL completa o dominio de instagram
    if (clean.contains('instagram.com/')) {
      final uri =
          Uri.tryParse(clean.startsWith('http') ? clean : 'https://$clean');
      if (uri != null && uri.pathSegments.isNotEmpty) {
        clean = uri.pathSegments.firstWhere(
          (seg) => seg.trim().isNotEmpty,
          orElse: () => '',
        );
      }
    }

    // Remover arrobas, espacios y slashes residuales
    clean =
        clean.replaceAll('@', '').replaceAll(' ', '').replaceAll('/', '').trim();

    // Quitar parámetros de consulta si quedaron pegados
    if (clean.contains('?')) {
      clean = clean.split('?').first;
    }
    return clean;
  }

  static String buildProfileUrl(String cleanHandle) {
    if (cleanHandle.isEmpty) return '';
    return 'https://www.instagram.com/$cleanHandle/';
  }
}
