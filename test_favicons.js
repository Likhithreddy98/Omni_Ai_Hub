const https = require('https');
const fs = require('fs');

function checkAndDownload(url, filename) {
  https.get(url, (res) => {
    console.log(url, res.statusCode);
    if(res.statusCode === 200) {
      res.pipe(fs.createWriteStream(filename));
    }
  });
}

checkAndDownload('https://s2.googleusercontent.com/s2/favicons?domain=chatgpt.com&sz=128', 'chatgpt.png');
checkAndDownload('https://s2.googleusercontent.com/s2/favicons?domain=gemini.google.com&sz=128', 'gemini.png');
checkAndDownload('https://s2.googleusercontent.com/s2/favicons?domain=claude.ai&sz=128', 'claude.png');
checkAndDownload('https://s2.googleusercontent.com/s2/favicons?domain=perplexity.ai&sz=128', 'perplexity.png');
