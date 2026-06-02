const fs = require('fs');
const https = require('https');

function download(url, dest) {
  https.get(url, (res) => {
    if (res.statusCode === 200) {
      res.pipe(fs.createWriteStream(dest));
    } else if (res.headers.location) {
        download(res.headers.location, dest);
    } else {
        console.error('Failed', url, res.statusCode);
    }
  }).on('error', (e) => {
    console.error(e);
  });
}

download('https://api.iconify.design/logos:chatgpt-icon.svg', 'app/src/main/res/drawable/ic_chatgpt.svg');
download('https://api.iconify.design/logos:google-gemini.svg', 'app/src/main/res/drawable/ic_gemini.svg');
download('https://api.iconify.design/logos:claude-icon.svg', 'app/src/main/res/drawable/ic_claude.svg');
download('https://api.iconify.design/simple-icons:perplexity.svg', 'app/src/main/res/drawable/ic_perplexity.svg');
